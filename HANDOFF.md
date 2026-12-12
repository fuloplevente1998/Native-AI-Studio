# TrainPilot – aktuális átadás (2026-12-12)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- Ok: a Gyors edzés lapból nyitott részlet előtt a lap bezárult, és a vissza csak a háttér-fülre (gyakran Kezdőlap) tért. Most `openExerciseDetail` a nyitott lapot a `NavViewState.quickWorkoutTab` mezőbe menti, `restoreNavigation` újranyitja.
- A gyakorlatkönyvtár-útvonal (lap) vissza-viselkedése változatlan; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött.
- Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## 1.7.7 · #554 és #556 közös kiadása
- Telefon 285000, Wear OS 285002. A kiadási jegyzet a docs/play-release-notes/1.7.7.md fájlban található.

## #468 · 12 offline videó cseréje (2026-12-12, fix/offline-clips-550)
- A 0bf1e3fa alapján hat elfogadott klip és két korábbi vágás (farmer-carry, kb-reverse-lunge), továbbá négy új klip, poszterek és manifest. A farmer sétánál enyhe fényváltás maradhat.
- Nullától számított zárt tartományok: lateral-lunge 60–193, leg-curl 8–142, arnold-press 50–124 (640-es kivágás), bird-dog 23–45 majd 44–24. A kettlebelles kitörésnél is fordított a visszaút.
- A dead-bug azonos oldali mozgása és a leg-press-calf térdhajlítása miatt ezekből a korábbi klip maradt. Helyben 140 egyedi videó és 140 poszter mérete és SHA-256 értéke, a 12 csere dekódolása rendben. Telefonos próba hátravan.

## 1.7.6 után · fix/trainpilot-four
- c2f2aa99 alapon felszerelésmentés adatcsere-védelemmel, WearCommandOutbox újrapróbálás és nyugták tesztje, posztercsere és 8 MiB gyorsítótár, offline videó 0,5×, 0,75× és 1× gombokkal a csúszka alatt.
- Készüléken ellenőrizendő a Bluetooth-kiesés, a listagörgetés memóriaigénye és a lejátszás.

## #468 · Videóvágás (2026-12-11, fix/video-loop-cuts)
- A b59db76c alapon öt offline klip, poszter és manifest frissült. Nullától számozott, zárt tartományok: pullup 1–69, hanging-leg-raise 15–87, t-bar-row 12–75.
- bench-press 13–48, reverse-crunch 10–36, majd visszafelé a köztes képek. Az irányváltásnál nincs ismételt végkocka.
- Helyben 140 médiaazonosító, méret és SHA-256, öt dekódolás, képminták rendben. Ellenőrizendő telefonon a visszaút és az ismétlés. A bird-dog és single-leg-seated-curl új felvételt igényel.

## Állapot – 1.7.6 (release/trainpilot-1.7.6)
- Közös alap b59db76c, #550 (10dd94e4), #551 (292b21f0), #552 (77ecf245). Egyenként zöld CI, a közös állapotot az Actions mutatja. [Kiadási szöveg](docs/play-release-notes/1.7.6.md).
- Az 1.7.5-test549 után a telefon 284900, a Wear 284902 marad. Play-feltöltés külön engedéllyel és belső kódemeléssel. A kézi ellenőrzés még nyitott.
- 1.7.7 gyűjtő (`claude/fixes-1-7-8`): kerek ikon gombok, lágy sorok, Heti célok. [FIXES](docs/FIXES_177_gyujto.md).

- Mind a 140 AI-videó kész (88 új/javított az 1.6.8 óta). [Play szöveg](docs/play-release-notes/1.7.md), [hibapontok](docs/FIXES_468_AI_VIDEOS_batch3.md).
- Play Console jelenlegi verzió: 1.6.7 (`284200`, a felhasználó megerősítette). Az 1.7 Play-jegyzet az 1.6.7 óta minden újítást tartalmaz (74 videó, alternatívák, Felszerelésem, Folytatás a kártyán).

## Alternatívák + „Az eszközeim” (#529, mainen)

- Csere módban alternatívák (kép, szűrők), csere előtt megerősítés; gyakorlatlistában poszter-bélyegkép (csak ha elfér). Részletek: [FIXES](docs/FIXES_alternativak.md).
- „Az eszközeim”: Beállítások → „Felszerelésem” lap és a Gyakorlatkönyvtár „Felszerelés” gomb első opciója; az edzésprofil `gear`/`location` mezőjét írja (nincs új tábla). Csak az ismert eltérést rejti, ismeretlent nem.
- Független átnézés lefutott, 4 hiba javítva. A régi felszereléscímkék és a vesszős rúd hibáját a fix/profile-gear-consistency ág kezeli (b59db76c, 2026-12-12).
- Közös címkék a tervezőben, előnézetben és szűrőkben. Állvány, ferdepad és súlyzós pad külön ellenőrzéssel. Mentési visszajelzés után aktiválódik a szűrő. Fizikai próba szükséges régi profillal és csak helyszínt módosító mentéssel.
- Fizikai ellenőrzés kell: 140 poszter görgetése, a lap 48 dp-s célok és a „Szerkesztés” a menüben.

## Gyakorlatlista átalakítás (#535, mainen)

- Lista/rács váltó (DataStore `exercise_library_view`), kapszula Indítás/Csere gomb (liquid: üveg, máshol lapos), 56 dp kép mindenhol, kompakt alternatívák, edzéskártyán [📱|⌚] csempe, alul Folytatás szünetben; értesítésben Szünet gomb, a Leállítás az appban a befejezés lapot nyitja. [FIXES](docs/FIXES_gyakorlatlista.md).
- Helyben nincs build; a CI-ban kell a fordítás és a tesztek. Fizikai ellenőrzés kell (liquid kinézet, rács, célméret).
- 1.7.1: csak a verziónév nő, a belső kód a következő sorszám. [Play szöveg](docs/play-release-notes/1.7.1.md).

## Programaktiválás – fix/program-activation-only (b59db76c, 2026-12-12)
- Aktiváláskor csak a kiválasztott azonosító mentődik, az előző írás befejezése után. A listasorrend csak a sorszámot módosítja. Gyakorlatsorrend és egyedi beállítás a meglévő natív szerkesztőn át mentődik. A hiányzó célprogram egyetlen sikertelen eredményt ad.
- EditedProgramSaveRegressionTest ellenőrzi a megőrzött adatokat, hiányzó programot és gyors váltást. Készüléken még ellenőrizendő az aktiválás utáni azonnali indítás.

## Nyitott / következő

- CI zöld → merge main → aláírt APK+AAB (`build_aab=true`) csak kifejezett engedéllyel; 4 fájl ellenőrzése
  (verzió, signer, hash, nyers XML tesztszám).
- AI-videó csomag nincs függőben; ha új klip jön: klip + poszter + manifest, ugyanazzal a módszerrel.
- Fizikai ellenőrzés órán: az edzésnézeti pill 30 dp-s érintési célja elég-e; ≈192 dp-s kijelzőn a pill nem fér ki.
- Szabály: merge, build, Play csak kifejezett engedéllyel; kódolás jóváhagyott mockup után, egy közös CI-körrel.

## 1.7.2 kész (#537/#538 mainen, release `v1.7.2-2847-72e54f5531b2`)

- Felszerelés chip egy sor, Alternatívák a részleteken, sorozatsor oszlopfejléc, képernyőkatalógus, fejléc ✎ testreszabás, fő nav felül/alul (Beállítások). [FIXES](docs/FIXES_172_gyujto.md), [Play szöveg](docs/play-release-notes/1.7.2.md).

## 1.7.3 kiadva (`v1.7.3-2848-3bf9e316342a`, telefon `284800`, Wear `284802`); 1.7.4 gyűjtő (`claude/fixes-1-7-4`)

- 1.7.3: kapszula gombcsalád, „Téma és testreszabás”, csempe-hézag. Készüléken nem ellenőrzött. [FIXES](docs/FIXES_173_gyujto.md).
- 1.7.4 kiadva; Play jegyzet (`docs/play-release-notes/1.7.4.md`) mostantól az 1.7-től minden újítást tartalmaz (HU/DE/EN/RO, telefon és Wear, mind ≤500 karakter). 1.7.6 gyűjtő mainen (#543). [FIXES](docs/FIXES_176_gyujto.md).
