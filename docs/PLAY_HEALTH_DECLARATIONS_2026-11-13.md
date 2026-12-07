# Play Health / FGS forrásmátrix –2026-11-13

Ez a meglévő deklarációk kódauditja, nem új engedélykérés és nem Google-jóváhagyás.
A Console Data safety/Health apps/Health Connect/FGS űrlapjait a tényleges
funkciók és adatkezelés szerint kell kitölteni; nem módosítjuk találgatás alapján.

| Engedélycsoport | Tényleges útvonal és felhasználói cél |
|---|---|
| 17 HC olvasási típus | HealthConnectRepository.READ_PERMS és Api34 olvasó/összesítő. Pulzus,nyugalmi pulzus,aktív/összes kcal,edzés,alvás,HRV,lépések,súly,testzsír,SpO2,VO2max,táv,sebesség,vérnyomás,vércukor,légzésszám. Kiválasztott szolgáltató napi/napló/edzés megjelenítése. |
| READ_HEALTH_DATA_IN_BACKGROUND | HealthBackgroundJob támogatási és külön engedélyvizsgálat; időszakos egészségnapló frissítése. Nem automatikusan granted. |
| WRITE_EXERCISE | HealthConnectRepository.Api34.write: ExerciseSessionRecord, stabil clientRecordId/clientVersion; külön írásengedély szükséges. Nem általános egészségadat-írás. |
| ACCESS_FINE_LOCATION / FGS location | Telefon: a `NativeWorkoutEditing.startGps` csak az aktuális, felhasználó által indított kültéri méréshez indul; a `DistanceTrackingService` ismételt GPS-mintákból útvonalat és távolságot számol, látható előtérszolgáltatás-értesítéssel. Wear OS: a `WearGpsRouteService193` az aktív, távolságalapú gyakorlatnál rögzít útvonalat, ha a felhasználó elindította, vagy az adott mozgáshoz korábban bekapcsolta az automatikus GPS-t; szintén látható hely-előtérszolgáltatás-értesítést mutat. Mindkét manifestben van pontos/hozzávetőleges hely és location FGS, de nincs `ACCESS_BACKGROUND_LOCATION`. |
| FGS specialUse | IntervalTimerService; a manifest subtype már megadja a workout countdown/audio-haptic/Wear clock projection célt. Console-hoz ugyanezt és a tényleges indítás/leállítás folyamatát kell bemutatni. |
| FGS connectedDevice | HealthBackgroundService BLE kapcsolat és adatlekérés, BleConnectionLease és configured/permission ellenőrzéssel. Nem a HC időszakos job helyettesítője. |
| Fotók | Saját privát tárhely; Android13+ rendszeres fotóválasztó. Nincs READ_MEDIA_*/széles tárolási engedély. Kamera külön felhasználói akció. |
| Egészségadat felhőmentése | TrainPilotSettingsStore healthBackupConsent alapból false. Nem állítható be automatikusan a kiadási űrlap kedvéért. |

Az olvasási engedélyeket nem töröltük pusztán a számuk miatt: van megfelelő
rekordolvasó funkció. A WRITE_EXERCISE és background jogosultságok továbbra is
külön vannak a17 olvasás listájától. A permission rationale és usage alias
exportálása platformkövetelmény; csak a kaput megkerülő StudioActivity lett lezárva.

Készülékes és Console-beli ellenőrzés szükséges: jogosultság megtagadása/visszavonása,
háttérfrissítés és értesítés/leállítás, egészségadat nélküli mód, SamsungSDK opcionális
elérhetősége, felhőmentés beleegyezés, tényleges store deklaráció és videóbizonyíték.

## ACCESS_FINE_LOCATION – telefonos és Wear OS nyilatkozat

A telefon ismételt, pontos GPS-mintákból számítja a felhasználó által elindított kültéri edzés útvonalát és összesített távolságát. Egyetlen helyadat nem ad folyamatos útvonalat vagy távot; a hozzávetőleges hely nem szolgáltatja a szükséges útvonalmintákat. Kézi távmegadás helyengedély nélkül is elérhető. Indítás után a hely-előtérszolgáltatás a kikapcsolt képernyő mellett is futhat, folyamatos értesítéssel; az app nem indít önálló, háttérben futó helyzetkövetést.

Wear OS-en az útvonalrögzítés a GPS-útvonal képernyőről indítható. A felhasználó egy támogatott kültéri mozgáshoz automatikus GPS-t is bekapcsolhat; ilyenkor a rögzítés a felhasználó által elindított edzéssel, és csak az alkalmas, aktív távolságalapú gyakorlat alatt indul. Az óra az app privát, biztonsági mentésből kizárt tárába menti a GPS-pontokat, majd útvonalszakaszokat küld a párosított telefon térképéhez. A telefon az útvonalpontokat szintén privát, biztonsági mentésből kizárt tárban tárolja. A koordináták nem részei a JSON/ZIP- vagy Drive-mentésnek; az edzés összesített távja és ideje a telefon mentési beállításai szerint bekerülhet.

A következő beküldés előtt a **Play Console → Alkalmazástartalom → Helyengedélyek** részen ellenőrizd a telefonos és Wear OS-kiadásokhoz tartozó nyilatkozatot, állapotot és feltöltött verziókat. A leírásban szerepeljen, hogy a kültéri útvonal- és távkövetéshez ismételt, pontos GPS-minták szükségesek, miért elégtelen a hozzávetőleges vagy egyszeri helyadat, továbbá hogy a mérést a felhasználó indítja vagy az adott mozgásnál előre bekapcsolta, és látható hely-előtérszolgáltatás fut. Rögzítsd az ellenőrzés dátumát, pontos verziókódokat/kiadásokat, a Console-ban látható állapotot és az esetleges kért bizonyítékot vagy teendőt. A Console élő állapotát ez a repómódosítás nem ellenőrizte. A felhasználó által közölt jelenlegi Console-kiinduló páros telefonon `283600`, Wear OS-en `283602`; a forráskódban következő kiadás célpárja 1.6.3 / telefon `283800` / Wear OS `283802`. Feltöltés előtt a Console tényleges verzióit és a nyilatkozat státuszát ellenőrizni kell.
