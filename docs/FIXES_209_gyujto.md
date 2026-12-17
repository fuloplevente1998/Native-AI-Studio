# FIXES 209 – óra mérés percekig „vár”, nyelvváltáskor villog a felület (#600, #601)

Két felhasználói jelzés egy körben, külön ágon (`fix/wear-sync-601-nyelv`), verzióemelés nélkül.
A kivizsgálás: a végigtrace-elt út és a gyökérokok szétválasztása (kódból igazolt / valószínű /
csak készülékes naplóval eldönthető) a két issue-ban rögzítve.

## #600 – a mérés/szinkron percekig áll, kézi óra-appnyitásra azonnal javul

Felhasználói tény (2026-12-17): edzés közben a telefon kb. 10 percig „órára vár” állapotot
mutatott; az óra app kézi megnyitására azonnal „óra mér” lett, és a szinkron megérkezett.

### Ok (kódból igazolt)
- Edzés közben a telefon sosem küldte újra az indítási kérést: csak indításkor/folytatáskor és
  Bluetooth-újracsatlakozáskor ment kérés. Ha a lánc elhalt, semmi nem élesztette fel.
- Az indítási kérés frissességi ablaka 15 mp volt (`WearMeasurementRequest351.fresh`): a késve
  ébredő órára érkező kérés csendben elvész.
- A telefon „adatra vár” állapota mintakor-alapú volt: 30 mp-nél régebbi `lastSampleAt` már
  „vár” állapotot adott, miközben az óra 15 mp-es szenzor-watchdogja minta nélkül is megújítja
  a nyugtát. Az 5 mp-es HS-kötegelés kérés, nem kézbesítési garancia: sötét kijelzőnél a
  Health Services ennél ritkábban is adhat mintát (a FIXES 207 gyűjtő is rögzíti).

### Javítás
- `LIVE_DATA_MS` 30 mp → **75 mp** (`PhoneMeasurementReconnect351`): a kért kötegelési ütem
  15-szöröse, a 45 mp-es nyugta-frissességi ablak fölött; valóban halott szenzor így is
  kb. 1 percen belül „vár” állapotot mutat.
- Kérésfrissesség 15 mp → **60 mp** (`shared/WearMeasurementRequest351`).
- **Korlátozott edzés közbeni újra-kérés** (`PhoneMeasurementReconnect351.maybeReRequest`):
  ha egy korábban megérkezett nyugta elavul és az edzés továbbra is telefon-tulajdonú, a telefon
  újraküldi az indítási kérést — legfeljebb **3 alkalommal**, növekvő szünettel (azonnal, +60 mp,
  +120 mp). Friss nyugta érkezésekor a keret újraindul. Sosem nyit Activity-t; a küldés a meglévő
  `send()` úton megy, annak minden őrével (admission, egyetlen node, capability). A tick a
  `TrainPilotAppRoot` 15 mp-es effektjéből jön aktív edzés alatt.
- **Élő-adat sáv** (felhasználó által jóváhagyott mockup, csak ez a sor módosul): az edzésfelület
  állapotfejében az állapotsor helyén valós adatnál egyetlen sor jelenik meg:
  **● Óra mér · ♥ {pulzus} bpm · 🔥 {kalória} kcal** — a nyugta meglévő `summary.heartRate` /
  `summary.totalCalories` mezőiből, protokollbővítés nélkül. Keskeny/nagybetűs elrendezésben
  ugyanez a sor a teljes állapotsorban jelenik meg; minden más elem változatlan, minden témában.

### Mi maradt készülékes ellenőrzésre
- Hogy az adott 10 percben a Health Services nem adott mintát, a `WearHealthService` folyamata
  halt meg, vagy a Data Layer akadt el, kódból nem dönthető el: legközelebbi előforduláskor az
  óra oldali `TrainPilot510` logcat + a telefonos nyugta-időbélyegek kellenek.
- Az élő sáv és a küszöbök viselkedése valódi órán, sötét kijelzővel.

## #601 – nyelvváltáskor villog a felület (az overlay út a ludas)

### Ok (kódból igazolt)
- A teljes app-felület `key(I18nOverlay.code)` blokkban volt (`repforge/app/MainActivity`):
  overlay-nyelv váltásakor a Compose az egész al­fát eldobta és nulláról építette — villanás,
  görgetési/`remember` állapotvesztés minden Android-verzión.
- A váltás kétlépcsős volt: `selectLanguageCode` előbb angolra állította a felületet, majd az
  aszinkron táblabetöltés után jött a második újraépítés (átmeneti angol felület).
- A beépített út (hu/en/de/ro) helyben cserél szöveget; ott csak az Android 13+ rendszer-locale
  miatti activity-recreate adhat villanást (FIXES 204, külön rögzített viselkedés, nem változott).

### Javítás
- A `key(I18nOverlay.code)` újraépítés **kivezetve**. A szövegek helyben cserélődnek:
  `I18nOverlay.en()` snapshot-state-et olvas, a `strings` példány nyelvkódonként új, a kevés
  `remember`-ben számolt fordított szöveg pedig célzottan kulcsolt (lásd lent).
- **Atomikus váltás**: `selectLanguageCode` előbb betölti a táblát (`I18nOverlay.select`), és a
  UI-állapot + perzisztálás csak utána vált — nincs átmeneti angol felület.
- `I18nOverlay.deactivate()`: beépített nyelvre váltáskor a tábla azonnal törlődik, még az
  állapotváltás előtt; generációs őr véd attól, hogy egy késett betöltés felélessze az elhagyott
  nyelvet.
- Célzott kulcsolás: `MuscleHeatmapCard` három `remember`-e (cím, alcím, időszak-feliratok) —
  ezek hívnak közvetlenül `I18nOverlay.en()`-t — kiegészült az `I18nOverlay.code` kulccsal, így
  két overlay nyelv között (ahol `lang` végig EN) sem marad régi szöveg.
- **Crossfade szándékosan nincs**: a gyökér-`AnimatedContent`/`Crossfade` a fade alatt kétszer
  komponálná a teljes fát, és a kimenő példány eldobása ugyanazt az állapotvesztést hozná vissza,
  amit a kör megszüntet. A helybeni, egyképkockás szövegcsere a célviselkedés.

### Mi maradt készülékes ellenőrzésre
- A váltás élménye valódi készüléken (különösen Android 13+ rendszer-locale recreate mellett):
  a két hatás időbeli lefutása csak ott mérhető.

## Teszt
- `WatchMeasurementResume510Test`: 30–75 mp-es mintakor is `ACTIVE_DATA`; `reRequestDue`
  korlát és backoff.
- `WatchMeasurementReceipt351Test`: kérésfrissesség 60 mp (határok: +60 mp friss, +61 mp nem).
- `WearBackgroundMeasurement351Test`: **szándékos teszt-frissítés** az új ablakhoz
  (+16 mp már egyezik, +61 mp nem).
- `WearStuckMirror510Test.measurementRequestSilentExitsAreLoggedWithAReason`: **szándékos
  teszt-frissítés** (CI #1318 után). A teszt a „lejárt" kérést 60 mp-es korral építette, ami a régi
  15 mp-es ablaknál egyértelműen lejárt volt, az új 60 mp-es ablaknál viszont pont a befoglaló
  határon friss — így a kérés nem „expired", hanem „noSnapshot" kimenetet kapott. A produkciós
  naplózás változatlan (a lejárt kérés továbbra is `request expired` okkal naplózódik), ezért a
  teszt elavult kérése 120 mp-es korra frissült; mindkét állítás (expired + noSnapshot) teljes
  erővel megmaradt.
- `Fixes205I18nOverlayTest`: `deactivate()` azonnali törlés, utána új választás betölt.
- Új `Fixes209LanguageSwitchStateTest`: overlay-váltás helyben recompose-ol, a `remember`-állapot
  túlél (es → fr → törlés); forrásőr: a `key(I18nOverlay.code)` nem térhet vissza, a választó
  előtölti a táblát.
- CI: lásd a PR-t. Készüléken NEM ellenőrzött (lásd fent).

## CI-javítás: SourceSizeGuardTest (CI #1319)

- A `phone-a` shardon a `SourceSizeGuardTest.kotlinSourcesStayWithinTheirSizeLimit` bukott:
  a kör a `com/example/MainActivity.kt`-ba tett +10 sort (a stale-tick `LaunchedEffect` és az
  importja), így a fájl 1393 → **1403 sor** lett, a rögzített 1393-as legacy cap fölött.
- Javítás a REFACTOR_PLAN bontási mintája szerint (a cap változatlan, a guard nem gyengült):
  az AppRoot óra-mérési effektjei — a függő indítás (FIXES 206/208) és a stale-tick (FIXES 209) —
  változatlan törzzsel átkerültek az új `ui/components/WatchMeasurementEffects209.kt`
  composable-ba (39 sor); a `MainActivity.kt` 1390 sorra csökkent, egy hívósor maradt a helyén.
