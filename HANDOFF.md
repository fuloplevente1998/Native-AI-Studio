# TrainPilot – aktuális átadás (2026-12-13)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## 1.7.8 · 287000 Play-jelölt (2026-12-13; #560…#563 + fixes-1-7-17)
- Verzió: `versionName` 1.7.8 marad, belső kód: telefon 287000, Wear OS 287002 (a felhasználó döntése: az 1.7.8 / 286000 / 286002 már fent van a Playben, ezért csak a kód emelkedett). A kiadás tagje `v1.7.8-2870-<sha12>`, nem előzetes. [Play-szöveg](docs/play-release-notes/1.7.8.md). A feltöltést a felhasználó végzi; a régi `v1.7.8-2860-a98cd2abf7f2` a már feltöltött build.
- Új a 286000 óta (fixes-1-7-17): időkorlátos (≤25 mp) részleges CPU-ébrentartás a telefonról kért órás mérés indítási ablakában (`WearStartWakeHold.kt`, `WearBackgroundMeasurement`, `WearHealthService`), mert sötét kijelzőnél később indult a mérés. Készüléken NEM ellenőrzött; nem tudni, mennyi késés az üzenetkézbesítés a kódunk futása előtt. A felhasználó szerint az első pulzusminta azonnali nyugtája (`WearLivePublishGate`) után a zöld jelzés 2–3 mp alatt jön, szünet után a folytatás szinte azonnali.
- Az 1.7.8 tartalma: kompakt aktív edzés fejléc, óra-státusz pont, késleltetett szünet (60 mp), ▶ videó a cserénél, kétoldali stopper, térerő-sávos visszajelzés (`FeedbackLevelStrip`; edzés közben szint után 3 mp-pel automatikus tovább), program/gyakorlat lenyitás, kompakt program-szerkesztő, Fejlődés | Fotók | Statisztika fülek, egysoros izom-összegzés, napló-szerkesztő sűrű sorokkal és összecsukott visszajelzés-sorral (`FeedbackSummaryHeader`). Részletek: docs/FIXES_179…184_gyujto.md.
- Készüléken NEM ellenőrzött: Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, automata oldalváltás haptikája, 60 mp-es szünet lejárta, „Good morning” névváltás, a wakelock hatása.
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen).



## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- Ok: a Gyors edzés lapból nyitott részlet előtt a lap bezárult, és a vissza csak a háttér-fülre (gyakran Kezdőlap) tért. Most `openExerciseDetail` a nyitott lapot a `NavViewState.quickWorkoutTab` mezőbe menti, `restoreNavigation` újranyitja.
- A gyakorlatkönyvtár-útvonal (lap) vissza-viselkedése változatlan; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött.
- Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## 1.7.7 · #554 és #556 közös kiadása
- Telefon 285000, Wear OS 285002. A kiadási jegyzet a docs/play-release-notes/1.7.7.md fájlban található.
