# The Hacker – Android projekt

A The Hacker egy Xiaomi 13T-re szánt, magyar nyelvű, helyben futó Android biztonsági eszköztár.

## Funkciók
- Wi-Fi hálózatok listázása (Android jogosultságokkal és rendszerkorlátozásokkal)
- Bluetooth LE eszközök keresése
- NFC címkeazonosító és technológiák olvasása
- Saját helyi Wi-Fi hálózat elérhető eszközeinek felderítése
- Hálózati kapcsolat alapadatai
- Android szenzorok listázása
- Infravörös adó ellenőrzése és rövid tesztjel
- Alapvető root-jelenlét ellenőrzés

## Automatikus APK-fordítás
A projekt feltöltése után a GitHub Actions automatikusan lefordítja a debug APK-t.
A letölthető fájl a repository Actions lapján, a sikeres futás Artifacts részében található.

## Fontos Android-korlátozások
- Wi-Fi kereséshez Android-verziótól függő hely- és közeli eszköz jogosultságok kellenek; a rendszer a keresések gyakoriságát korlátozhatja.
- Bluetooth LE kereséshez Bluetooth-jogosultság kell.
- NFC csak támogatott hardverrel és bekapcsolt NFC-vel működik.
- Az IR adó csak akkor használható, ha a telefon gyártói rendszere az Android Consumer IR API-n keresztül elérhetővé teszi.
- Az Android nem enged tetszőleges Wi-Fi monitor módot vagy csomagbefecskendezést egy normál alkalmazásnak.
- A root ellenőrzése csak egyszerű jelzés, nem biztonsági tanúsítvány.
- A helyi hálózati vizsgálat csak azon a Wi-Fi hálózaton fut, amelyhez a telefon csatlakozik.

## Biztonságos használat
Csak saját vagy kifejezetten engedélyezett eszközökön és hálózatokon használd.
