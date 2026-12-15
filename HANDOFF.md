# TrainPilot – aktuális átadás (2026-12-15)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd; a 2026-12-14-es részletek: [HANDOFF_2026-12-15_elozmeny.md](docs/archive/HANDOFF_2026-12-15_elozmeny.md)).

## 1.7.12 · 287700 Play-jelölt (2026-12-15; #574, #576, FIXES 192 + 193)
- Kiadás kész: `v1.7.12-2877-00434774d973` (telefon 287700, Wear 287702). Tanulság: (1) main CI/aláírás futása alatt NE merge-elj docs-only commitot a mainre (az aláírás kihagyta a build jobokat; kézi `workflow_dispatch` kellett). (2) A wear `androidx.fragment:fragment:1.8.6` KELL (nélküle `lintVitalRelease` bukik, #576). (3) `PhoneScreenCatalogJvmTest` `exercise-detail-EN-1-false` egyszer elbukott (`performMeasureAndLayout called during measure layout`), újrafuttatva zöld; ok nem bizonyított, ismétlődésnél vizsgálandó.
- Következő buildkör: [Play-javaslatok](docs/PLAY_JAVASLATOK_KOVETKEZO_BUILD.md) (DataStore ≥1.2.1, az 1.2.0 kihagyandó; 16 kB határidő 2027-02-01; szimbólum-figyelmeztetés lezárva).
- Verzió (1.7.12, felhasználói döntés): `versionName` 1.7.12, belső kód: telefon 287700, Wear OS 287702; kiadás-tag `v1.7.12-2877-<sha12>`; [Play-szöveg](docs/play-release-notes/1.7.12.md) (a FIXES 192 tartalmát írja le; a FIXES 193 javításai nincsenek benne). A feltöltést a felhasználó végzi. A `v1.7.11-test572-2876-feed0e7d95a2` TESZT-kiadás (nem Play) a FIXES 192 első APK-ja volt.
- FIXES 192 ([gyűjtő](docs/FIXES_192_gyujto.md)): Kezdőlap program-lenyitás lag (korlátos festék + egy animáció; kódból levezetett ok, nem mért), új program-szerkesztő/lista megjelenés (`ProgramEditorControls.kt`), `ndk debugSymbolLevel = SYMBOL_TABLE`: a kész AAB-ban NINCS natív szimbólum (az AndroidX `.so` lecsupaszított), a Play-figyelmeztetés marad. 16 kB: mind a 12 `.so` igazított.
- FIXES 193 ([gyűjtő](docs/FIXES_193_gyujto.md)), megjelenés: Programok lap 4 dp margó és egy lekerekített keret, törlés-csempe 56×48, glow-s ovális −/+ (csak a szerkesztőben), óra/telefon váltó jelölt festékkel. Készüléken NEM ellenőrzött.
- FIXES 193, átnézői javítások (A–O, saját átnéző ügynök): GPS-kapcsoló KI + Kültéri Start nem omlaszt (`startForeground` a visszautasítás előtt), testsúly-dialógus érvénytelen szövegnél tilt, lista csak tartós adatból, éjfél-„ma” és heti számláló, tartós mentés `NonCancellable`, EN/DE/RO szalagok, 4 további lencsés kártya paint-only nyitáskor, „—” üres időszaknál, wear függőség-tisztítás (a `kotlinx-serialization-json` és a gson marad). Nem készült: Room `exportSchema`, Drive-összefésülés, óra-deeplink, `FLAG_SECURE`, `WearHealthService` átrendezés (tulajdonosi döntés). Készüléken NEM ellenőrzött: GPS-indítás, éjfél, lencsés kártyák.
- Készüléken NEM ellenőrzött: a Kezdőlap-lenyitás simasága, a szerkesztő megjelenése minden Liquid témán.

## Korábbi kiadások (rövid)
- 1.7.11 / 287600 (#571, FIXES 191): a kijelölés a témák saját színében (chip, fülpár, kapcsoló, jelölőnégyzet); a `Fixes190RegressionTest` kitöltés-küszöbe szándékosan 2 → 1,5:1. Nyers `Checkbox` hívások (Beállítások, Google, edzés-sorok) és a Coach-csempék változatlanok.
- 1.7.10 / 287500 (#570, FIXES 190): közös jelölt festék (`MarkedSelection.kt`), keretes lapcímek, Felszerelésem ✓ jel; hátra: ✓ további chip-soroknál (készülék-teszt után).
- 1.7.9 / 287400 (#560…#568, FIXES 189): áttetsző alsó nav-sáv, kompakt előnézet, saját háttérkép gomb kivezetve (a mentett kép nem törlődik; a fotó-jelenet kód nem használt, külön takarítás). 1.7.8 és 1.7.7 részletei az archívumban.
- Készüléken NEM ellenőrzött (korábbiak): Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, 60 mp-es szünet lejárta, wakelock hatása; a hosszabb (több perces, szünetes) órás pulzus-próba; ha a jelzés sötétben újra „Óra vár”-ra vált, a teljes edzés alatti mód (akkuköltséggel) külön döntés.
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen); eldobható előnézeti ágak: `claude/fixes-190-preview*`, `claude/fixes-191-preview*` (törlés csak a felhasználótól).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- A Gyors edzés lapból nyitott részletnél a vissza most a nyitott lapot (`NavViewState.quickWorkoutTab`) állítja vissza; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött. Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).
