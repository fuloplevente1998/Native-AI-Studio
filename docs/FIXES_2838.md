# TrainPilot 1.6.3 (2838) · Wear hibapontok (#510, #367)

Forrás: [#510](https://github.com/fuloplevente1998/Native-AI-Studio/issues/510), [#367](https://github.com/fuloplevente1998/Native-AI-Studio/issues/367) 2026-12-08-i megjegyzése. Gyűjtő ág: `fix/wear-510-367`. Kódolás egy közös CI-körrel.

| # | Terület | Megfigyelt viselkedés | Elvárt működés | Állapot |
| --- | --- | --- | --- | --- |
| 1 | #367 kezdőlap | Felül egy második, kisebb „Telefon ↗” gomb látszik, miközben a bal oldali fő gombsorban is van Telefon gomb. | A felső duplikált gomb tűnjön el; a fő gombsorbeli maradjon. Futó edzésnél, ahol nincs oldalsó Telefon gomb, a felső sor marad a belépő. | Kész (`WearHomeDashboardState.topPhoneLineIsButton`) |
| 2 | #367 edzés közbeni lapozás | A mérések/napló oldalról (3. edzésoldal) nem lehet visszalapozni; a lapozás nem működik mindkét irányban. | Az edzés oldalai (edzés · vezérlők · mérések) között mindkét irányban lehessen lapozni; a rendszer vissza gesztusa és a működő vezérlők maradjanak. | Kész (`wearWorkoutGesturePage`, 0↔1↔2) |
| 3 | #510 mérés folytatása | Edzésből kilépve az edzés szünetel; visszatéréskor az órás mérés aktív jelzése nem tér vissza, az adat nem érkezik. | Visszatéréskor a mérés megbízhatóan folytatódjon vagy álljon helyre, az aktív jelzés és az adatfolyam legyen összhangban; ha nem állítható helyre, a felület jelezze és engedjen újraindítást. | Folyamatban |
| 4 | #510 aktív jelzés és adat | Az órás appból kilépve a telefon aktívnak jelzi a mérést, miközben az órás app előterében nincs adat. | Az aktív jelzés és a tényleges adatfolyam állapota egyezzen. | Folyamatban |
| 5 | #510 átadás telefon → óra | A telefonról átadott edzés nem érkezik meg az órára. | Az átadott edzés megbízhatóan jelenjen meg, a mérés és az adatfolyam aktív legyen. | Folyamatban |
| 6 | #510 visszaadás óra → telefon → óra | Az óráról indított edzés átvehető a telefonon, de a telefonról nem adható vissza az órának. | Az irányítás mindkét irányban működjön (ownership/epoch/ACK megőrzésével). | Folyamatban |

## Forráshelyek

- Kezdőlap: [WearHomeDashboard.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboard.kt) · [WearHomeDashboardState.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboardState.kt) · teszt `WearHomeDashboardStateTest`.
- Edzés közbeni lapozás: [WearWorkoutControlOverlay.kt](../wear/src/main/java/com/repforge/app/wear/ui/WearWorkoutControlOverlay.kt) · [WearWorkoutScreens.kt](../wear/src/main/java/com/repforge/app/wear/ui/WearWorkoutScreens.kt) · teszt `WearWorkoutGestureTest`.
- Méréskérés és visszaigazolás: [VmWatchMeasurement.kt](../app/src/main/java/com/example/ui/viewmodel/VmWatchMeasurement.kt) · [PhoneMeasurementReconnect351.kt](../app/src/main/java/com/repforge/app/PhoneMeasurementReconnect351.kt) · [WearHealthService.kt](../wear/src/main/java/com/repforge/app/wear/WearHealthService.kt) · [WearMeasurementRequest351.kt](../shared/src/main/java/com/repforge/shared/WearMeasurementRequest351.kt).
