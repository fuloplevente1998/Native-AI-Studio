# Óra (Wear OS) vizuális előnézet – CI képernyőképek

Csak debug/teszt/CI eszköz. A kiadási (`release`, `optimized`) APK/AAB-ba nem kerül: minden előnézeti kód
a `wear/src/debug`, `wear/src/androidTest` és `wear/src/testDebug` alatt van. Termék-viselkedés, verzió,
aláíró változatlan. A `wear/build.gradle.kts` csak `testInstrumentationRunner`-t és `androidTestImplementation` függőségeket kapott.

## Futtatás

- GitHub Actions → **TrainPilot Wear visual preview (emulator)** → *Run workflow*, ág: `ci/wear-visual-preview`
  (vagy `main` a merge után), `capture_mode`: `auto` (alap) | `emulator` | `jvm`.
  CLI: `gh workflow run trainpilot-wear-visual-preview.yml --ref ci/wear-visual-preview -f capture_mode=auto`
  (ehhez a workflow-nak már a default ágon kell lennie; addig a PR-trigger fut).
- Bootstrap: a `ci/wear-visual-preview` ágról nyitott PR automatikusan futtatja (más PR-en a job kimarad).
- Eredmény: artifact `trainpilot-wear-visual-preview-<run>-<attempt>` (7 nap):
  `emulator/raw/<dp>-<állapot>.png` (nyers 454×454 emulátorpixel), `emulator/round/…` (kerek maszkkal, ahogy az órán látszik),
  `emulator/manifest.json` (SHA, API, ujjlenyomat, system image, méret/dpi/`isScreenRound`, PNG sha256),
  ill. tartaléknál `jvm/<dp>/<állapot>.png`. `source.txt` mondja meg, melyik a forrás (`primary=emulator|jvm-fallback`);
  emulátorképet csak sikeres emulátoros lépés után számol.

**Elsődleges:** Wear OS emulátor (`system-images;android-34;android-wear;x86_64`, ha nincs: android-33, majd android-30 x86),
`wearos_large_round` profil, 454×454 px panel; a három logikai méret `wm density`-vel: 176 dp = 413 dpi, 192 dp = 378 dpi,
216 dp = 336 dpi. **Tartalék:** Robolectric natív grafika (`WearVisualPreviewJvmTest`, 176/192/216 dp kerek
qualifier) – nem emulátorpixel. `auto` módban csak akkor fut, ha az emulátoros lépés elbukik.

## Állapotok (minden méreten)

A valódi `TrainPilotWearApp` renderel (`WearVisualPreviewActivity`), a fixture csak a processz memóriájában él
(`WearVisualPreviewFixtures`): nincs tárba írás, telefonra küldés, naplózás. Health payload nincs, ezért a
pulzussor a valódi hiányzó állapotot mutatja („♥ –”), sosem 0-t. A `WearVisualPreviewContext` a preferenciákat
memóriában tartja, a szolgáltatás-kötést/-indítást elutasítja, így a napi egészség kód nem éri el a Health Servicest.
Állapotonként friss Activity indul (Intent extra `wearVisualPreviewState`), normál RESUMED életciklussal.
Kép csak akkor mentődik, ha az Activity RESUMED, fókuszban van, a kért állapotot kirajzolta, és a `dumpsys window`
`mCurrentFocus` a képkészítés előtt és után is a preview ablak; óralap vagy más ablak esetén a teszt hibával bukik.
Az app nyelve per-app locale-lal `hu-HU` (`emulator/app-locale.txt`; a rendszer en-US marad).
Diagnosztika méretenként: `emulator/diagnostics/` (teljes és szűrt logcat, `dumpsys activity`/`window` fókusz).

**SysUI overlay (2. futás, 19be94c3):** az API 34 Wear emulátor első boot után a `TrayInitializationOverlay` ablakot
tartja fókuszban, ezért a teszt sosem kapott fókuszt. Javítás: a script beállítja a `device_provisioned`/`user_setup_complete`
jelzőket, letiltja a setupwizardot (csak emulátor), és méretenként `settle_focus` (Settings-próba, koppintás/söprés/BACK,
max. 150 s; napló `diagnostics/focus-settle-*.txt`, képek `settle-*.png`, ablaklista `windows-*.txt`). Ha az overlay mégis
fókuszban marad, a teszt csak akkor fogad el képet, ha az emulátor-képernyőkép ≥97%-ban megegyezik a preview ablak saját
felületével (`PixelCopy`, ±24/csatorna) – azaz semmi nem takarja; `meta-<dp>.json` `verification` mezője:
`window-focus` vagy `pixel-verified:<arány>`.

1. futás (PR #521, 97bd6e62) tanulsága: egyetlen Activity + `show()` + STARTED-on tartott kompozíció mellett csak
az első állapot látszott, a többi az óralapot mutatta; ezért váltottunk állapotonkénti friss indításra és fókuszkapura.

| Kód | Állapot |
|---|---|
| `a-home-idle` | kezdőlap, nincs edzés |
| `b-home-phone-controls` | kezdőlap, futó edzés, telefon vezérel → „⌚ Átvétel” |
| `c-home-watch-controls` | kezdőlap, futó edzés, óra vezérel → „📱 Átadás” |
| `d-workout-watch` | edzésképernyő (sorozat), óra vezérel → „📱 Átadás” pill (ha elfér), pulzus „♥ Mérés indul…” |
| `e-workout-phone` | edzésképernyő, telefon vezérel (átadás utáni véglegesített állapot) → „⌚ Átvétel” pill, „♥ Mérés indul…” |
| `e2-workout-phone-awaiting` | edzésképernyő, telefonos automata vár (`awaitingPhone`) → alsó „… Telefon” |
| `f-overlay-watch` | vezérlő-overlay, óra vezérel |
| `g-overlay-phone` | vezérlő-overlay, telefon vezérel |
| `h-handover-requesting` | „Átvétel kérése…” (függő `handoff193`, cél: óra) |
| `i-workout-paused` | szünetelő edzés (óra vezérel) |
| `j-workout-no-signal` | edzésképernyő, érzékelő `unavailable` (csak állapotjelző, érték nincs) → „♥ – nincs jel” |

A „Mérés indul…” állapot valódi: minta nélkül az első ~7 mp-ben látszik; a `WearPulseWaitClock` horgonyát az Activity
állapotonként nullázza, így minden állapot friss indulásként renderel.

## Telefon vizuális előnézet (JVM)

Workflow **TrainPilot phone visual preview (JVM)** (`.github/workflows/trainpilot-phone-visual-preview.yml`,
`workflow_dispatch` + PR a `ci/wear-visual-preview` ágról). `app/src/testDebug/.../PhoneVisualPreviewJvmTest.kt` a valódi
composable-öket rendereli Robolectric natív grafikával (393×852 dp, xhdpi), DEMO adattal (beépített katalógus + demó
program; nincs tár, felhasználói adat vagy mérés). Nem emulátorpixel; emulátoros telefon-job nincs (a meglévő
`trainpilot-visual-preview.yml` a widgetekhez). Artifact `trainpilot-phone-visual-preview-<run>-<attempt>`: `jvm/*.png`,
`manifest.json` (SHA, méret, sha256), nyers JUnit XML. A teszt a fő JVM-regresszióban is fut (nincs skip).

| Kód | Képernyő |
|---|---|
| `p1-home-idle` | kezdőlap, nincs edzés |
| `p2-home-livebar-watch-owned` | kezdőlap + élő sáv, óra vezérel → letiltott Befejezés, „Visszavétel” |
| `p3-home-livebar-phone-owned` | kezdőlap + élő sáv, telefon vezérel → Folytatás/Befejezés |
| `p4-active-workout-watch-owned` | súlyzós edzésképernyő, óra vezérel → „Edzés visszavétele” |
| `p5-active-workout-phone-owned` | súlyzós edzésképernyő, telefon vezérel |
| `p6-exercise-detail-still` | gyakorlat részletei (Goblet guggolás) a beépített mozdulat-állóképpel (koppintásra videó) |

## Elemzés (i): hol látszik csak „Telefon” az edzésfelületen

1. **Overlay középső gomb „↗ Telefon”** – `ui/WearWorkoutControlOverlay.kt:139-153`: ha `workoutPause == null &&
   timerPause == null && onPhoneControl != null`. A `WorkoutPager` ezt adja (`ui/WearWorkoutScreens.kt:128-136`), ha a
   telefon a tulajdonos, de `canControlPhone` hamis (`controlProtocol367 ≥ 2 && nativeExecutionProtocol == 2 && generation > 0`).
   Valószínű eset: óra→telefon átadás után a véglegesítés törli a `nativeExecutionProtocol`/`generation` mezőt
   (`shared/.../WorkoutOwnership193.kt:229-231`), ezért nincs távoli szünet, csak „Telefon” (= `onOpenPhone`). Készüléken nem igazolt.
2. **Alsó fő gomb „… Telefon” (letiltva)** – `ui/WearWorkoutFooterUi367.kt:42-43`, állapot `WearWorkoutFooter367.kt:27`
   (`automation.awaitingPhone`, beállítja `MainActivity.kt:877`, `WearUndo188.kt:65`).
3. **Pihenő „↗”** – `ui/WearWorkoutV2.kt:72,96-97` (telefonos vezérlés, ha nincs visszavonás/állítás).
4. **Edzésmenü „Vezérlés telefonon”** – `ui/WearWorkoutMenuAndSummary.kt:45-46`.

Az Átvétel/Átadás ma csak a kezdőlapon (`WearHomeDashboard.kt:153,189-198`) és az overlay második sorában van
(`ui/WearWorkoutControlOverlay.kt:161-172`; csak #193 edzésnél, `WearHandover.kt:17-27`). Az overlay csak koppintásra
nyílik és 3 mp után bezár, az 1. oldalon (sorozatképernyő) nincs belépési pont. **Javasolt hely (mockup után):**
(a) overlay középső slot: `handover == TAKE_OVER` és nincs szünet-cél esetén „↗ Telefon” helyett „⌚ Átvétel”
(ugyanaz a `wearHandoverDispatch`); (b) edzésmenü 45-46. sor: „Vezérlés telefonon” mellé/helyett az Átvétel/Átadás
pill; (c) `e2` állapotban a letiltott „… Telefon” mellé az Átvétel. Új szinkronszabály nem kell, csak a meglévő
`onRequestOwnership193`/`openOnPhone` belépési pont.

## Elemzés (ii): miért ~6–7 mp után jelenik meg a pulzus

Lánc: indítás `MainActivity.kt:640-648` → `startHealthIfEnabled` → `WearHealthService.start` (`WearHealthService.kt:363-367`)
→ előtérszolgáltatás, `setUpdateCallback` (`:179`) → `onRegistered` (`:227-238`) → `getCurrentExerciseInfoAsync` (`:161`)
→ `getCapabilitiesAsync` (`:193`) → `startExerciseAsync` (`:209-217`, csak ekkor `owned`, a korábbi callback eldobva `:269`).

Okok, becsült súllyal:
1. **Optikai (PPG) szenzor bemelegedése** – a Health Services `ACQUIRING`-ot jelez (`:251-263`), amíg nincs érvényes
   minta; ez tipikusan több másodperc, és a UI ilyenkor szándékosan „–”-t mutat (`WearWorkoutFooter367.kt:55`,
   `WearHomeDashboardState.kt:194`). Ez a fő ok, kódból nem gyorsítható tetszőlegesen.
2. **Három egymás utáni async hívás** a regisztráció után (`:161`, `:193`, `:209`) – kb. 1–2 mp.
3. **„acquiring” visszaállítás ismételt indításnál** – minden `startHealthIfEnabled` hívás (pl. a telefon visszhangzott
   snapshotja `MainActivity.kt:566`, `onResume` `:527`, adatfrissítés `:628`) azonos ID-val `onStartCommand`-ot ad
   (`WearHealthService.kt:128`) → `checkSensorHealth(force=true)` → `heartRateAvailability = "acquiring"` (`:102-116`).
   Ez a következő mintáig (`WearHealthStore.kt:9-16` állítja vissza „available”-re) elrejti a már meglévő pulzust; az
   indulás első másodperceiben több ilyen esemény jön, ami meghosszabbíthatja a „–” szakaszt.
4. **UI mintavétel** – a `healthTick` 1 s-onként olvas (`MainActivity.kt:95-132`, `refreshHealth` `:222-234`), a
   `WearPinnedPulse` 1 s-onként frissít (`ui/WearWorkoutFooterUi367.kt:62-71`): +0–2 mp.

**Biztonságos javaslat (nem implementált):**
- *Jelzés:* `WearWorkoutPulse` kapjon „indul” állapotot, ha a summary ugyanarra az edzésre `state ∈ {starting, reconnecting}`
  vagy `heartRateAvailability == "acquiring"` és még nincs minta; ekkor „♥ Mérés indul…” (tompított), szám nélkül.
  Helye: `WearWorkoutFooter367.kt:48-60` + `ui/WearWorkoutFooterUi367.kt:71`; a hiányzó mérés továbbra sem 0.
- *Javítás:* a `force` ellenőrzés (`WearHealthService.kt:114-116`) ne írja felül az „available”-t, ha az utolsó minta
  friss (pl. `lastSampleAt` ≤ 15 s); csak valóban elakadt frissítésnél (`lastUpdateReceivedAt` > 15 s) legyen „acquiring”.
  Regressziós teszt: friss minta + ismételt start → a pulzus látható marad.
- *Opcionális gyorsítás:* `ExerciseClient.prepareExerciseAsync(WarmUpConfig)` az indítás előtti képernyőn a szenzor
  előmelegítésére – csak külön engedéllyel, tulajdon-ellenőrzéssel (más app futó edzése), és a megszakítás lezárásával.
- *UI késés:* `refreshHealth` a `trainpilot_wear_health` prefs változására is fusson (listener) az 1 s-os poll mellett.

## Helyben nem ellenőrizhető

Fordítás, emulátor boot, a Wear system image elérhetősége, `wearos_large_round` profil, Robolectric renderelés:
csak a GitHub Actions futás igazolja. Helyben csak `git diff --check`, YAML- és `bash -n` ellenőrzés futott.
