package hu.mazsi.thehacker

import android.Manifest
import androidx.activity.ComponentActivity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.ConsumerIrManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.net.InetAddress
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private val worker = Executors.newSingleThreadExecutor()
    private var nfcAdapter: NfcAdapter? = null
    private val seenBle = linkedSetOf<String>()

    private val permissionLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val denied = result.filterValues { !it }.keys
            if (denied.isEmpty()) toast("Jogosultságok megadva.")
            else toast("Néhány jogosultság hiányzik: ${denied.joinToString()}")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(0xFF090D12.toInt()) }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 30)
        }
        scroll.addView(content)
        setContentView(scroll)

        content.addView(TextView(this).apply {
            text = "THE HACKER"
            textSize = 30f
            setTextColor(0xFF36F2A5.toInt())
            gravity = Gravity.CENTER
            letterSpacing = 0.14f
        })
        content.addView(TextView(this).apply {
            text = "XIAOMI 13T • ETHICAL SECURITY TOOLKIT"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xFF8DA3B8.toInt())
            setPadding(0, 5, 0, 20)
        })
        status = TextView(this).apply {
            text = "Állapot: készenlét"
            textSize = 14f
            setTextColor(0xFFB7C7D8.toInt())
            setPadding(14, 14, 14, 14)
            setBackgroundColor(0xFF141E29.toInt())
        }
        content.addView(status)

        addSection("WI-FI TOOLKIT")
        addButton("Wi-Fi hálózatok keresése", "A közelben sugárzott hálózatok listázása") { scanWifi() }
        addButton("Wi-Fi beállítások megnyitása", "Rendszerbeállítások") {
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
        }

        addSection("BLUETOOTH TOOLKIT")
        addButton("BLE eszközök keresése", "Bluetooth Low Energy eszközök felderítése") { scanBluetooth() }
        addButton("Bluetooth beállítások", "Párosítás és rendszerengedélyek") {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }

        addSection("NFC TOOLKIT")
        addButton("NFC állapot ellenőrzése", "NFC hardver és bekapcsolt állapot") { checkNfc() }
        addButton("NFC címke olvasás", "Tarts egy NFC-címkét a telefonhoz") { enableNfcReader() }

        addSection("NETWORK SECURITY")
        addButton("Saját helyi hálózat vizsgálata", "A helyi hálózat elérhető eszközeinek felderítése") { scanLocalNetwork() }
        addButton("Hálózati adatok", "IP-cím és kapcsolat") { showNetworkInfo() }

        addSection("HARDWARE TOOLKIT")
        addButton("Telefon szenzorainak listája", "A rendszer által elérhető érzékelők") { showSensors() }
        addButton("GPS beállítások", "Helymeghatározás") {
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }

        addSection("INFRARED TOOLKIT")
        addButton("IR hardver ellenőrzése", "Infravörös adó támogatás") { checkIr() }
        addButton("Teszt IR-jel küldése", "Rövid tesztminta 38 kHz-en") { sendIrTest() }

        addSection("ROOT / RENDSZER")
        addButton("Root állapot ellenőrzése", "Csak ellenőrzés, nem módosítja a rendszert") { checkRoot() }

        content.addView(TextView(this).apply {
            text = "FONTOS: Csak saját vagy kifejezetten engedélyezett eszközökön és hálózatokon végezz vizsgálatot. Az Android biztonsági korlátozásai miatt egyes funkciókhoz külön engedély vagy külső hardver szükséges."
            textSize = 12f
            setTextColor(0xFF8DA3B8.toInt())
            setPadding(4, 24, 4, 8)
        })
    }

    private fun addSection(label: String) {
        content.addView(TextView(this).apply {
            text = label
            textSize = 13f
            letterSpacing = 0.12f
            setTextColor(0xFF36F2A5.toInt())
            setPadding(2, 24, 2, 8)
        })
    }

    private fun addButton(label: String, description: String, action: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 13, 15, 13)
            setBackgroundColor(0xFF141E29.toInt())
        }
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(0xFF36F2A5.toInt())
            setBackgroundColor(0xFF1C2B38.toInt())
            setOnClickListener { action() }
        }
        val desc = TextView(this).apply {
            text = description
            textSize = 11f
            setTextColor(0xFF9BAFC2.toInt())
            setPadding(3, 5, 3, 0)
        }
        box.addView(button)
        box.addView(desc)
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 })
    }

    private fun setStatus(message: String) {
        status.text = "Állapot: $message"
    }

    private fun request(vararg permissions: String): Boolean {
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
            return false
        }
        return true
    }

    private fun scanWifi() {
        if (!request(Manifest.permission.ACCESS_FINE_LOCATION)) {
            setStatus("Wi-Fi kereséshez helyengedély szükséges.")
            return
        }
        val wifi = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
        if (!wifi.isWifiEnabled) {
            setStatus("Kapcsold be a Wi-Fi-t.")
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            return
        }
        @Suppress("DEPRECATION")
        val started = wifi.startScan()
        @Suppress("DEPRECATION")
        val results = wifi.scanResults
        val lines = results.take(40).map {
            "SSID: ${it.SSID.ifBlank { "(rejtett)" }} | BSSID: ${it.BSSID} | ${it.frequency} MHz | ${it.level} dBm"
        }
        showResult("Wi-Fi találatok (${results.size})", lines.ifEmpty {
            listOf(if (started) "A keresés elindult. Próbáld újra néhány másodperc múlva." else "Nincs elérhető találat.")
        })
    }

    private fun scanBluetooth() {
        val perms = if (Build.VERSION.SDK_INT >= 31) arrayOf(
            Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT
        ) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (!request(*perms)) {
            setStatus("Bluetooth engedély szükséges.")
            return
        }
        val manager = getSystemService(BluetoothManager::class.java)
        val adapter: BluetoothAdapter? = manager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            setStatus("Bluetooth nem elérhető vagy ki van kapcsolva.")
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            setStatus("BLE kereső nem érhető el.")
            return
        }
        seenBle.clear()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = try { result.device.name ?: "Ismeretlen eszköz" } catch (_: SecurityException) { "Nincs névengedély" }
                val item = "$name | ${result.device.address} | RSSI: ${result.rssi} dBm"
                if (seenBle.add(item)) runOnUiThread { setStatus("BLE találatok: ${seenBle.size}") }
            }
            override fun onScanFailed(errorCode: Int) {
                runOnUiThread { setStatus("BLE keresési hiba: $errorCode") }
            }
        }
        try {
            scanner.startScan(callback)
            setStatus("BLE keresés folyamatban (10 másodperc).")
            worker.execute {
                Thread.sleep(10_000)
                try { scanner.stopScan(callback) } catch (_: Exception) {}
                runOnUiThread {
                    showResult("Bluetooth LE találatok (${seenBle.size})",
                        seenBle.toList().ifEmpty { listOf("Nem található eszköz.") })
                }
            }
        } catch (e: Exception) {
            setStatus("Bluetooth hiba: ${e.message}")
        }
    }

    private fun checkNfc() {
        val adapter = nfcAdapter
        setStatus(when {
            adapter == null -> "A telefon nem jelentett NFC hardvert."
            adapter.isEnabled -> "NFC elérhető és be van kapcsolva."
            else -> "NFC elérhető, de ki van kapcsolva."
        })
    }

    private fun enableNfcReader() {
        val adapter = nfcAdapter
        if (adapter == null) {
            setStatus("NFC hardver nem található.")
            return
        }
        if (!adapter.isEnabled) {
            startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
            setStatus("Kapcsold be az NFC-t, majd próbáld újra.")
            return
        }
        setStatus("NFC olvasási mód aktív. Érints a telefonhoz egy címkét.")
        adapter.enableReaderMode(this, { tag -> runOnUiThread { displayTag(tag) } },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V, null)
    }

    private fun displayTag(tag: Tag) {
        val tech = tag.techList.joinToString()
        val id = tag.id.joinToString("") { "%02X".format(it) }
        showResult("NFC címke", listOf("Azonosító: $id", "Technológiák: $tech",
            "Megjegyzés: a védett bankkártyaadatok nem olvashatók ki ezzel az eszközzel."))
    }

    override fun onPause() {
        super.onPause()
        try { nfcAdapter?.disableReaderMode(this) } catch (_: Exception) {}
    }

    private fun scanLocalNetwork() {
        val wifi = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        val ip = wifi.connectionInfo.ipAddress
        if (ip == 0) {
            setStatus("Csatlakozz Wi-Fi hálózathoz.")
            return
        }
        val prefix = "${ip and 0xff}.${(ip shr 8) and 0xff}.${(ip shr 16) and 0xff}"
        setStatus("Saját helyi hálózat vizsgálata: $prefix.0/24")
        worker.execute {
            val found = mutableListOf<String>()
            for (host in 1..254) {
                val address = "$prefix.$host"
                try {
                    val inet = InetAddress.getByName(address)
                    if (inet.isReachable(180)) found.add("$address – válaszol")
                } catch (_: Exception) {}
            }
            runOnUiThread {
                showResult("Helyi hálózati eszközök (${found.size})",
                    found.ifEmpty { listOf("Nem érkezett válasz. Ez nem bizonyítja, hogy nincsenek eszközök.") })
            }
        }
    }

    private fun showNetworkInfo() {
        val wifi = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        val info = wifi.connectionInfo
        val ip = info.ipAddress
        val ipText = if (ip == 0) "Nincs Wi-Fi IP-cím" else
            "${ip and 0xff}.${(ip shr 8) and 0xff}.${(ip shr 16) and 0xff}.${(ip shr 24) and 0xff}"
        showResult("Hálózati adatok", listOf("IP-cím: $ipText",
            "Wi-Fi: ${if (wifi.isWifiEnabled) "bekapcsolva" else "kikapcsolva"}",
            "Kapcsolat: ${info.supplicantState}"))
    }

    private fun showSensors() {
        val manager = getSystemService(SENSOR_SERVICE) as SensorManager
        val sensors = manager.getSensorList(Sensor.TYPE_ALL)
        val lines = sensors.map {
            "${it.name} | ${it.vendor} | típus: ${it.type} | fogyasztás: ${it.power} mA"
        }
        showResult("Elérhető szenzorok (${sensors.size})", lines.ifEmpty { listOf("Nem található szenzor.") })
    }

    private fun checkIr() {
        val ir = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager
        setStatus(if (ir?.hasIrEmitter() == true) {
            "IR adó elérhető. Frekvenciatartomány: ${ir.carrierFrequencies.joinToString { "${it.minFrequency}-${it.maxFrequency} Hz" }}"
        } else "Az Android nem jelez elérhető IR-adót.")
    }

    private fun sendIrTest() {
        val ir = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager
        if (ir?.hasIrEmitter() != true) {
            setStatus("Nem található IR-adó.")
            return
        }
        try {
            ir.transmit(38_000, intArrayOf(9000, 4500, 560, 560, 560, 1690, 560, 560))
            setStatus("Teszt IR-jel elküldve.")
        } catch (e: Exception) {
            setStatus("IR hiba: ${e.message}")
        }
    }

    private fun checkRoot() {
        val paths = arrayOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/app/Superuser.apk")
        val detected = paths.any { java.io.File(it).exists() }
        setStatus(if (detected) "Lehetséges root hozzáférés észlelve. Ez nem teljes körű bizonyíték."
            else "Root nem észlelhető. A vizsgálat nem garantálja a root hiányát.")
    }

    private fun showResult(title: String, lines: List<String>) {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(0xFF101923.toInt())
        }
        panel.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(0xFF36F2A5.toInt())
            setPadding(0, 0, 0, 8)
        })
        lines.forEach { line ->
            panel.addView(TextView(this).apply {
                text = line
                textSize = 12f
                setTextColor(0xFFD4E0EA.toInt())
                setPadding(0, 4, 0, 4)
            })
        }
        content.addView(panel)
        setStatus("$title – kész")
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        super.onDestroy()
        worker.shutdownNow()
    }
}
