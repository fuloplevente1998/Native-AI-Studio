# TrainPilot – aktuális átadás (2026-12-13)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## 1.7.8 · 287300 Play-jelölt (2026-12-14; #560…#567 + fixes-1-7-21)
- Verzió: `versionName` 1.7.8 marad, belső kód: telefon 287300, Wear OS 287302 (a felhasználó döntése: az 1.7.8 / 286000 / 286002 már fent van a Playben, ezért csak a kód emelkedett; a köztes 287000 / 287100 / 287200 felülíródik). A kiadás tagje `v1.7.8-2873-<sha12>`, nem előzetes. [Play-szöveg](docs/play-release-notes/1.7.8.md). A feltöltést a felhasználó végzi; a régi `v1.7.8-2860-a98cd2abf7f2` a már feltöltött build.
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
