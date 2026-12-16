# FIXES 198 – dizájnjavítások a Liquid készülékképek alapján

Forrás: a felhasználó 36 smaragd Liquid képernyőképe (1.7.13-test583) és a [dizájn audit](DIZAJN_AUDIT_2026_12.md).
Minden pont előtte/utána mockupon jóváhagyva („Mehet mind … a videó gomb maradhatna piros”).

| # | javítás | hely |
| --- | --- | --- |
| 1 | Liquid-on a nyers `primary` kitöltés közel fehér; 12 gomb `TrainPilotGlassPrimaryButton`-ra (üveg anyag) | Edzésmódok „Előnézet”, Gyors edzés, videó-dialógus, edzés-dokk, Napló, Óra, GPS, gyakorlat-részlet, naptár, engedélyek |
| 2 | Kikapcsolt kapcsoló: Liquid-on halvány (`textSecondary .62`) és kicsi gomb (a fény csak bekapcsolva); lapos témán mindkét állapot a palettából | `TrainPilotControls.kt` (`TrainPilotSwitch`) |
| 3 | Piros „Videó” gomb – **nem változott** (felhasználói döntés) | – |
| 4 | „Folytatom” Liquid-on fedő felületet kap, nem látszik át rajta a dokk | `ActiveWorkoutBottomBar.kt` (`WorkoutFinishSheet`) |
| 5 | Sűrű sorozatsorban csak „1.”, egy sorban (nem „1. / soro / zat”) | `JournalEditorDialog.kt` |
| 6 | A Fejlődés csempéin nincs „–” a szám után; hiányzó érték maga „—” | `ProgressVolumeAndMuscle.kt` |
| 7 | Színes emoji → téma-színű vonalas ikon: kültéri sportok, szív (pulzus), naptár, fájdalom | `OutdoorActivityIcons.kt`, `PlannedDateLineText.kt`, `OutdoorGpsDashboard.kt`, `QuickWorkoutHubSheet.kt`, `PlannerControls.kt`, `FeedbackLevelStrip.kt` |
| 8 | Rövid feliratok: „Galaxy Watch7” (modellkód nélkül), „Kalória/pulzus” | `HomeScreen.kt` (`compactWatchName`), `OutdoorGpsDashboard.kt` |
| 9 | Edzés-dokk erős felső vonala csak lapos témán | `ActiveWorkoutBottomBar.kt` (`activeWorkoutDockFrame`) |
| 10 | Adatvédelmi szöveg elhalványul a „Bezárás” fölött, amíg van még szöveg | `ScrollEdgeFade.kt`, `SettingsMainScreen.kt` |
| 11 | Gyakorlatkönyvtár: külön kerek kártyák (22 dp) 8 dp réssel, vonal nélkül; alcím két sorban | `ExerciseLibraryRows.kt`, `ExerciseLibraryScreen.kt` |
| 12 | Naptárcella 14 dp sarok, a szám és a jelvény középen, jelvény pirulában | `PlannerControls.kt` (`calendarDayShape`), `CalendarPlannerScreen.kt` |

A 10. pontból a Programok fejléc és a galéria elhalványítása szándékosan kimaradt: a #585 jóváhagyott szabálya
szerint ott a tartalom az üveg fejléc/sáv alá csúszik, egy elhalványítás ezzel ütközne.
A Visszajelzés chipek „⚠️ Fájdalom” szövegcímkéi változatlanok.

## Tesztek

- `Fixes198RegressionTest` – mind a 12 pont (forrás-őr: minden `primary` kitöltésű gomb üveg gomb; tiszta
  függvények: `compactWatchName`, emoji nélküli dátumsor 4 nyelven).
- Szándékos, jóváhagyott állítás-frissítés (a 📅 a dátumszövegből ikonná vált): `HomePlannedTodayUntilMidnightRegressionTest`,
  `Collector2779UiRegressionTest`, `Collector2772UiRegressionTest` – a szöveg most „Holnap, 10:00”, „Ma, 10:00 · …”.

Adat, Room, DataStore, szinkron, ownership, aláíró és csomagnév érintetlen; kizárólag megjelenítés.
Készüléken NEM ellenőrzött.

## FIXES 199 – könyvtár: Liquid marad a könnyű lista, lapos témán kisebb margó

- **Liquid:** a felhasználó készülékes tapasztalata szerint a soronkénti üveg-kártya a Liquid listákon akadozott
  (emiatt lettek korábban egy panelre, vonallal elválasztva átalakítva). A Liquid könyvtár ezért visszakapja a
  bevált könnyű listát: átlátszó sorok, köztük hajszálvonal, soronként nincs csempe, perem vagy keret.
  A #587 utáni aláírás leállt (felhasználói döntés), így az 1.7.14 már ezzel a javítással készül.
- **Lapos témák:** a kártya marad (`surfaceCard`, 22 dp, 1 dp keret), de az oldalmargó 8 → 4 dp: a CI-renderen
  (`trainpilot-phone-visual-preview`, HU, 1,0×) a „Döntött törzsű evezés – kétkezes rúddal” két sorban sem fért ki.
- Mindkét változatban marad a kétsoros alcím. Teszt: `Fixes198RegressionTest`
  (`libraryRowsAreCardsOnFlatThemesAndTheLightListOnLiquid`, szándékosan átírva).
