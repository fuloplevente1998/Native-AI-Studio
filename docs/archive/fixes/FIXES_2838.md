# TrainPilot 1.6.3 (2838) · Wear hibapontok (#510, #367)

Forrás: [#510](https://github.com/fuloplevente1998/Native-AI-Studio/issues/510), [#367](https://github.com/fuloplevente1998/Native-AI-Studio/issues/367) 2026-12-08-i megjegyzése. Gyűjtő ág: `fix/wear-510-367`. Kódolás egy közös CI-körrel.

| # | Terület | Megfigyelt viselkedés | Elvárt működés | Állapot |
| --- | --- | --- | --- | --- |
| 1 | #367 kezdőlap | Felül egy második, kisebb „Telefon ↗” gomb látszik, miközben a bal oldali fő gombsorban is van Telefon gomb. | A felső duplikált gomb tűnjön el; a fő gombsorbeli maradjon. Futó edzésnél, ahol nincs oldalsó Telefon gomb, a felső sor marad a belépő. | Kész (`WearHomeDashboardState.topPhoneLineIsButton`) |
| 2 | #367 edzés közbeni lapozás | A mérések/napló oldalról (3. edzésoldal) nem lehet visszalapozni; a lapozás nem működik mindkét irányban. | Az edzés oldalai (edzés · vezérlők · mérések) között mindkét irányban lehessen lapozni; a rendszer vissza gesztusa és a működő vezérlők maradjanak. | Kész (`wearWorkoutGesturePage`, 0↔1↔2) |
| 3 | #510 mérés folytatása | Edzésből kilépve az edzés szünetel; visszatéréskor az órás mérés aktív jelzése nem tér vissza, az adat nem érkezik. | Visszatéréskor a mérés megbízhatóan folytatódjon vagy álljon helyre, az aktív jelzés és az adatfolyam legyen összhangban; ha nem állítható helyre, a felület jelezze és engedjen újraindítást. | Kód kész, CI és készülékteszt függ: a telefon a még friss, folytatás előtti „paused” nyugtát nem fogadja el indulásként (`confirmsRunningRequest`), ilyenkor a látható óraapp-indítás tartalék fut; a sáv „nem folytatódott” jelzést ad 15 s után; az óra a kéréskor a folytatást is újra alkalmazza (`REFRESH_CONFIRMATION`), halott szolgáltatásnál (megmaradt „active” jelző) helyreállít, helyreállítható hibát újrapróbál. |
| 4 | #510 aktív jelzés és adat | Az órás appból kilépve a telefon aktívnak jelzi a mérést, miközben az órás app előterében nincs adat. | Az aktív jelzés és a tényleges adatfolyam állapota egyezzen. | Kód kész, CI és készülékteszt függ: „Órás mérés aktív” csak valódi pulzusmintával (≤30 s, azonos órai órán); egyébként „aktív · adatra vár”. Az előtérbeli adathiány oka napló nélkül nem igazolható → `TrainPilot510` diagnosztika. |
| 5 | #510 átadás telefon → óra | A telefonról átadott edzés nem érkezik meg az órára. | Az átadott edzés megbízhatóan jelenjen meg, a mérés és az adatfolyam aktív legyen. | Diagnosztika kész, kiváltó ok készüléknapló nélkül nem igazolható: az óra naplózza a pillanatkép-elutasítás okát (`snapshotRefused …`) és a távoli indítás időtúllépését; a telefon a háttérbeli átvételi elutasítás okát a sávban is mutatja. |
| 6 | #510 visszaadás óra → telefon → óra | Az óráról indított edzés átvehető a telefonon, de a telefonról nem adható vissza az órának. | Az irányítás mindkét irányban működjön (ownership/epoch/ACK megőrzésével). | Diagnosztika kész, ok nem igazolt: a telefon `autoPrepareIncomingOwnershipIfEligible` minden elutasítást elnyelt (pl. stopper fut, GPS, epoch/kérés eltérés) → most rögzíti és a „nem sikerült: …” üzenetben megmutatja; az óra az átvételi kérés elutasítását (`ownershipRequest pendingCommands/…`) naplózza. |

## Forráshelyek

- Kezdőlap: [WearHomeDashboard.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboard.kt) · [WearHomeDashboardState.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboardState.kt) · teszt `WearHomeDashboardStateTest`.
- Edzés közbeni lapozás: [WearWorkoutControlOverlay.kt](../wear/src/main/java/com/repforge/app/wear/ui/WearWorkoutControlOverlay.kt) · [WearWorkoutScreens.kt](../wear/src/main/java/com/repforge/app/wear/ui/WearWorkoutScreens.kt) · teszt `WearWorkoutGestureTest`.
- Méréskérés és visszaigazolás: [VmWatchMeasurement.kt](../app/src/main/java/com/example/ui/viewmodel/VmWatchMeasurement.kt) · [PhoneMeasurementReconnect351.kt](../app/src/main/java/com/repforge/app/PhoneMeasurementReconnect351.kt) · [WearHealthService.kt](../wear/src/main/java/com/repforge/app/wear/WearHealthService.kt) · [WearMeasurementRequest351.kt](../shared/src/main/java/com/repforge/shared/WearMeasurementRequest351.kt).

## 1.6.5 (2840) · átadás-nyomkövetés

Az 1.6.4 eszközpróbán az átadás továbbra sem működött: az órán „Az edzés még nem érkezett meg”, a telefonon „Az edzés átadása nem kapott visszaigazolást”, elutasítási ok nélkül. A hibaüzenetek mostantól okkódot is mutatnak, hogy a következő próbából kiderüljön, hol akad el.

- Telefon: `(óra kérése: <ok>)` vagy `(az órától nem érkezett kérés)`; okok: `watchSyncDisabled`, `phoneRevisionOlder`, `expiredOrClockBehind`, `clockAhead`, `otherWorkout`, `workoutNotActive`, `closing`, `answered`.
- Óra: `(kód: <ok>)`; okok: `noPeer`, `multiplePeers`, `otherNode`, `expired`, `storeRefused`, `sent`, `nincs kérés`.
- Gyanú (nem bizonyított): óra–telefon órakülönbség >15 s a kérés időbélyegén.

## 1.6.6 (2841) · olvasható átadási kód az órán

Az 1.6.5 eszközpróbán a telefonról indított edzésnél az óra üzenete a kerek kijelzőn levágódott, a kód nem látszott. Az óráról indított, telefonra átvett és visszaadott edzés működik. Az óra üzenete most rövid: `Az edzés nem érkezett meg` + új sorban `<ok> / <utolsó átadási vagy elutasítási ok>`. Az első rész megmondja, hogy az óra tárolt edzése más azonosítójú (`workoutMissing`) vagy azonos azonosítójú, de régebbi revíziójú (`olderRevision`); a második a pillanatkép elutasításának oka (`snapshotRefused …`) vagy az átadási kérés kimenete (`handoff…`).

## 1.6.7 (2842) · a lezárt jelölés eredete

Az 1.6.6 eszközpróbán a telefonról indított edzésnél az óra `workoutMissing / snapshotRefused closed`, a telefon `(óra kérése: answered)` üzenetet mutatott: a telefon válaszolt, az óra a friss edzés azonosítóját már lezártnak tekintette (tombstone). Az 1.6.7 minden lezárás-jelölésnél eltárolja az okát (`inactiveSnapshot`, `mirrorSuperseded`, `phoneClosureAccepted`, `phoneDiscard`, `cleared`) és idejét, és az óra üzenete kiírja (`closed <ok> <mp>s <noCurrent|sameAsCurrent|otherCurrent>`). Javítás még nincs: a fantom edzések elleni tombstone-szabályt nem lazítjuk az ok ismerete nélkül.

Megállapodás: verziót csak a felhasználó jelzésére emelünk (Play előtt); eszközpróbához a következő körökben a verzió marad 1.6.7.

## Beragadás javítás (1.6.7 marad)

Gyanú (nem bizonyított): az óra egy régi, félbemaradt telefon-tulajdonú tükröt tart, és a telefon új edzését nem telepíti, mert annak revíziója nem nagyobb (pl. nullázódott telefonos számláló vagy az óra összefésülésével megemelt tükör-revízió), így a `mirrorSuperseded` nem lép életbe.

- Öngyógyítás: telefon-tulajdonú tükör (nincs órás automatika, függő átadás, controlIntent/resumeIntent, kimenő parancs) helyére települ a telefon explicit aktív, telefon-tulajdonú, epoch nélküli új edzése más azonosítóval, ha bizonyíthatóan később indult: `started` újabb a tükörénél, és a telefonos `syncedAt` nem korábbi az új `started`-nél. A régi ID tombstone-t kap (`mirrorStartedLater`), napló `mirrorReplaced startedLater` (a tartós tombstone után). Lezárt új ID, inaktív pillanatkép, órás/függő/intent/outbox állapot esetén nincs csere.
- Naplózás: a néma elutasítások okkódot kapnak (`snapshotRefused invalidJson|inactiveFenced|closureNotAccepted|unparsable|localDraftWins|mirrorTombstoneFailed|mirrorDropFailed`), a háttérbeli méréskérés kilépései (`request noSource|expired|closed|noSnapshot|noOrigin|originMismatch …|notPhoneOwned|paused|handoffPending|duplicate|disabled`). A sikeres `handoffRequest sent` nem írja felül a korábbi elutasítás okát az óra hibaüzenetében.
- Teszt: `WearStuckMirror510Test`. CI és készülékteszt függ.

## Tükör-kidobás szűkítése (1.6.7 marad)

Eszközpróba (1.6.7 + #516): az új telefonos edzés nem települ, az óra `workoutMissing` + `snapshotRefused closed mirrorSuperseded …`. Valószínű ok (kódból levezetve, készüléknapló nélkül nem bizonyított): a #516 a kisebb revíziójú új edzést (N) telepítette és a régi tükröt lezárta, majd a régi, nagyobb revíziójú állapot újra megérkezett, és a 2809-es `mirrorSuperseded` csak az ID-eltérést és a nagyobb revíziót nézte, ezért N-t dobta el és zárta le.

- A tükör nem dobható ki, ha a bejövő ID már lezárt (a saját inaktív jelölése előtt vizsgálva), vagy a bejövő bizonyíthatóan régebbi: aktívnál a `started` korábbi a tükörénél; inaktívnál (nincs `started`) a telefonos `syncedAt` korábbi a tükör `started`-jénél. Hiányzó vagy nem `Z` végű időpont semmit nem bizonyít: a 2809-es szabály változatlan.
- Bizonyíthatóan korábban indult, más azonosítójú aktív állapot a tükröt nem írja felül: `snapshotRefused olderWorkout`.
- Inaktív, más azonosítójú állapot továbbra is a saját ID-jét zárja le (`inactiveSnapshot`); a tükröt csak a 2809-es esetben (nem lezárt ID, nagyobb revízió, nem bizonyíthatóan régebbi) dobja ki – ez a fantom edzés elleni védelem, megmarad.
- Okkód: #516-os út `mirrorStartedLater`, régi út `mirrorSuperseded`; a `mirrorReplaced startedLater|superseded` napló a sikeres tombstone után.
- Óraüzenet: sikeres pillanatkép-telepítés után az elavult `snapshotRefused …` helyén `snapshotOk` áll; a kérés-hibák (`Request …`) maradnak.
- Teszt: `WearStuckMirror510Test` (régi tükör visszajátszása, régebbi/lezárt/inaktív állapot, pozitív 2809 eset, hiányzó/offsetes `started`, `snapshotOk`). CI és készülékteszt függ.
