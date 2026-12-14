# TrainPilot – aktuális átadás (2026-12-14)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## FIXES 190 · fixes-1-7-23 (2026-12-14, draft PR, verzióemelés nélkül)
- Felhasználói jelzés: a Felszerelésem lapon Liquid témán alig látszik a kijelölés, a lap monoton (cím és szekciók keret nélkül); „Teljes appra mehet”. Új közös jelölt festék (`MarkedSelection.kt`: paletta-akcentű átmenet, fényes perem, halo, ≥ 4,5:1 címke) a `TrainPilotFilterChip`-en (~40 hely), a programlista fülpáron, a könyvtár nézet-váltón és az edzésmód-választón; ✓ jel a Felszerelésem chipjein; keretes fejléc + szekció-kártyák (`TrainPilotSheetSections.kt`), `TrainPilotFormSheet` címe Liquidben keretes. [FIXES 190](docs/FIXES_190_gyujto.md). Jóváhagyott mockup (A/B kép). Készüléken NEM ellenőrzött; a CI-t a PR hordozza.
- A saját címsorú lapok (Egészség, Statisztika, Naptár, Programok, Haladás tanács, Edzés befejezése, Témák stb.) címe Liquidben ugyanazt a keretet kapja (`TrainPilotSheetTitleFrame`, más témán változatlan).
- Hátra: ✓ további chip-soroknál (készülék-teszt után); kiadás/verzió a felhasználó döntése.

## 1.7.9 · 287400 Play-jelölt (2026-12-14; #560…#568 + fixes-1-7-22)
- Verzió (1.7.9, felhasználói döntés): `versionName` 1.7.9, belső kód: telefon 287400, Wear OS 287402; kiadás-tag `v1.7.9-2874-<sha12>`; [Play-szöveg](docs/play-release-notes/1.7.9.md). Az 1.7.8 / 287300 (#567–#568) a kiadásban van (`v1.7.8-2873-2b74a301ddc4`). A feltöltést a felhasználó végzi.
- Új (fixes-1-7-22, FIXES 189): (A) Liquid, alsó navigáció: ugyanolyan áttetsző üvegsáv, mint a fejléc, a tartalom alatta folyik (Kezdőlap, Edzés, Egészség, Coach, Beállítások; `GlassAwareScaffold.bottomBarShown`, `LocalGlassBottomInset`); a többi útvonal padolt. (B) A Liquid csúszka alatti előnézet kompakt (92 dp). (C) A saját háttérkép gomb és funkció kivezetve; a korábban elmentett kép nem törlődik, a mentés megőrzi, a fotó-jelenet kód nem használt (külön takarítás). Készüléken NEM ellenőrzött; a #568 main-futás zöld volt, ez a PR CI-ra vár.
- 1.7.8 háttér: az 1.7.8 / 286000 / 286002 a Playben volt, a köztes 287000…287300 kódok felülírták (`versionName` 1.7.8 maradt); [Play-szöveg](docs/play-release-notes/1.7.8.md).
- A felhasználó készülékteszt-eredménye: az első pulzusminta azonnali nyugtája (`WearLivePublishGate`) után kijelzővel a zöld jelzés 2–3 mp alatt jön, szünet után a folytatás szinte azonnali. A ≤25 mp-es CPU-ébrentartás (fixes-1-7-17, `WearStartWakeHold.kt`) a sötét kijelzős késést NEM szüntette meg: a telefon „Óra vár”-t mutat a csukló megbillentéséig, a hátérszenzor-engedély „Mindig”.
- Új (fixes-1-7-18, FIXES 185/A): csak a telefonról kért indításnál egyszeri 5 mp-es pulzus-kötegelés (`WearStartBatchingBoost.kt`, `WearHealthService.capabilities`/`persist`), az első új minta után (legfeljebb 90 mp) vissza alapra; szünet/folytatás és látható indítás nem kapja. Felhasználói készülékteszt (287100): sötét órakijelzővel a telefon ~5–6 mp alatt „Óra mér”-t mutat, az óra kijelzőjét nem ébreszti, 1 percig folyamatosan zöld; a hosszabb (több perces, szünetes) próba hátra. Ha a jelzés később sötétben újra „Óra vár”-ra vált, a teljes edzés alatti mód (akkuköltséggel) külön döntés.
- Új (fixes-1-7-19, FIXES 186/A): ha az órás funkció be van kapcsolva, de az óra nem elérhető (pl. lemerült), az edzés-fejlécben a [📱 | ⌚] váltó marad: a telefon aktív, az óra fele kiszürkül és nem koppintható, „Óra nem elérhető” felirattal (`TrainPilotUiState.showWatchHandoverTile`, `StudioWorkoutHandoverBar`); órás funkció nélkül marad a „Vezérlés: 📱” szöveg. Jóváhagyott mockup; készüléken NEM ellenőrzött.
- Új (fixes-1-7-20, FIXES 187): (A) Liquid téma, Fejlődés fülsáv: a Fotók fül is megkapja a folyékony csepp-nyúlást (a csepp átnyúlik rá, a galéria-lap alatt ott marad, bezáráskor visszamegy az aktív lapra; `ProgressTabScreen`, `TrainPilotUiState.openSheetRoute`). (B) Alsó navigáció beállítása után a fejlécben nem marad üres Liquid kapszula-keret (`TopHeaderAndNav`: a nav-sor háttere csak felül). Készüléken NEM ellenőrzött.
- Új (fixes-1-7-21, FIXES 188): a #567 main CI-jén egyszer elhasalt a `ProgramCalendarRemovalRegressionTest` (teszt-oldali időzítés: az adatcsere azonnal hibázik, ha a naptár-író még tartja az adatzárat); a teszt most megvárja az írót. Emiatt a #567 main-futásán aláírás/kiadás nem készült, a 287300 kiadás ennek a javításnak a merge-éből lesz. Termékkód nem változott.
- Az 1.7.8 tartalma: kompakt aktív edzés fejléc, óra-státusz pont, késleltetett szünet (60 mp), ▶ videó a cserénél, kétoldali stopper, térerő-sávos visszajelzés (`FeedbackLevelStrip`; edzés közben szint után 3 mp-pel automatikus tovább), program/gyakorlat lenyitás, kompakt program-szerkesztő, Fejlődés | Fotók | Statisztika fülek, egysoros izom-összegzés, napló-szerkesztő sűrű sorokkal és összecsukott visszajelzés-sorral (`FeedbackSummaryHeader`). Részletek: docs/FIXES_179…184_gyujto.md.
- Készüléken NEM ellenőrzött: Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, automata oldalváltás haptikája, 60 mp-es szünet lejárta, „Good morning” névváltás, a wakelock hatása.
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen).



## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- Ok: a Gyors edzés lapból nyitott részlet előtt a lap bezárult, és a vissza csak a háttér-fülre (gyakran Kezdőlap) tért. Most `openExerciseDetail` a nyitott lapot a `NavViewState.quickWorkoutTab` mezőbe menti, `restoreNavigation` újranyitja.
- A gyakorlatkönyvtár-útvonal (lap) vissza-viselkedése változatlan; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött.
- Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## 1.7.7 · #554 és #556 közös kiadása
- Telefon 285000, Wear OS 285002. A kiadási jegyzet a docs/play-release-notes/1.7.7.md fájlban található.
