# TrainPilot – aktuális átadás (2026-12-13)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## 1.7.8 Play-jelölt (2026-12-13; #560 + #561 + #562 + #563)
- Verzió: 1.7.8, telefon 286000, Wear OS 286002 (a felhasználó döntése; az 1.7.8-at még nem töltötte fel a Playbe, ezért a kód marad). Tiszta `versionName`, nem előzetes kiadás. [Play-szöveg](docs/play-release-notes/1.7.8.md). A feltöltést a felhasználó végzi. A #563 merge-éből készülő kiadás (`v1.7.8-2860-<sha12>`) váltja a korábbi `v1.7.8-2860-df048c114695`-öt: az régebbi tartalmú, azonos kóddal; csak az újat töltse fel (a régit a felhasználó törli a GitHub felületen).
- Új: kompakt aktív edzés fejléc, óra-státusz pont, késleltetett szünet (60 mp), ▶ videó a cserénél, kétoldali stopper, térerő-sávos visszajelzés (`FeedbackLevelStrip`; edzés közben szint után 3 mp-pel automatikus tovább, `rememberExerciseFeedbackNext`), program/gyakorlat lenyitás egy animációval, kompakt program-szerkesztő, Fejlődés | Fotók | Statisztika fülek, egysoros izom-összegzés, napló-szerkesztő sűrű sorokkal és összecsukott visszajelzés-sorral (`FeedbackSummaryHeader`), óra: első pulzusminta azonnal az élő nyugtába (`WearLivePublishGate`, #510 kiegészítés).
- Részletek: docs/FIXES_179…183_gyujto.md. Készüléken NEM ellenőrzött: Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, automata oldalváltás haptikája, 60 mp-es szünet lejárta, „Good morning” névváltás, és hogy az órás mérés zöld jelzése valóban hamarabb jön-e (a 7. mp körüli késés feltételezett oka a nyugta 5 mp-es fojtása, kódolvasásból; mérés nem készült).
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen).



## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- Ok: a Gyors edzés lapból nyitott részlet előtt a lap bezárult, és a vissza csak a háttér-fülre (gyakran Kezdőlap) tért. Most `openExerciseDetail` a nyitott lapot a `NavViewState.quickWorkoutTab` mezőbe menti, `restoreNavigation` újranyitja.
- A gyakorlatkönyvtár-útvonal (lap) vissza-viselkedése változatlan; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött.
- Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## 1.7.7 · #554 és #556 közös kiadása
- Telefon 285000, Wear OS 285002. A kiadási jegyzet a docs/play-release-notes/1.7.7.md fájlban található.
