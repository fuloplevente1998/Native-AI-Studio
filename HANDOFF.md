# TrainPilot – aktuális átadás (2026-12-12)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## 1.7.8 Play-jelölt (2026-12-13; #560 + #561 + kiadási commit)
- Verzió: 1.7.8, telefon 286000, Wear OS 286002 (a felhasználó döntése; az 1.7.7 bizonytalan, ezért kódemelés). Tiszta `versionName`, nem előzetes kiadás. [Play-szöveg](docs/play-release-notes/1.7.8.md). A feltöltést a felhasználó végzi. Az előző teszt-build: `v1.7.7-test561-2850-29206a2f34b0`.
- Új: kompakt aktív edzés fejléc, óra-státusz pont, késleltetett szünet (60 mp), ▶ videó a cserénél, kétoldali stopper (1 óra, opcionális automata oldalváltás), térerő-sávos visszajelzés (`FeedbackLevelStrip`), program/gyakorlat lenyitás egy animációval, kompakt program-szerkesztő, napválasztó kapszula, Fejlődés | Fotók | Statisztika fülek, rövidebb címek, egysoros izom-összegzés (részletek), napló-szerkesztő egy keret/gyakorlat sűrű sorokkal.
- Részletek: docs/FIXES_179…182_gyujto.md. Készüléken NEM ellenőrzött: Liquid megjelenés, sűrű napló-sorok, automata oldalváltás haptikája, 60 mp-es szünet lejárta, „Good morning” névváltás meglévő telepítésen.
- Nyitott: hosszú címek teljes-app átnézése telefonképekből; a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen).



## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- Ok: a Gyors edzés lapból nyitott részlet előtt a lap bezárult, és a vissza csak a háttér-fülre (gyakran Kezdőlap) tért. Most `openExerciseDetail` a nyitott lapot a `NavViewState.quickWorkoutTab` mezőbe menti, `restoreNavigation` újranyitja.
- A gyakorlatkönyvtár-útvonal (lap) vissza-viselkedése változatlan; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött.
- Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## 1.7.7 · #554 és #556 közös kiadása
- Telefon 285000, Wear OS 285002. A kiadási jegyzet a docs/play-release-notes/1.7.7.md fájlban található.
