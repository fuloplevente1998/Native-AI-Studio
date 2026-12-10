# Gyakorlatlista: lista/rács, kapszula gomb, kompakt csere, edzéskártya (1.7.1 jelölt)

Jóváhagyott mockupok (liquid és sima téma): `mock7`–`mock11` a felhasználóval egyeztetve. Adat, ownership/epoch/ACK
és mentés logika nem változott; csak megjelenítés + egy kis UI-beállítás (nézet).

| # | Kérés | Megoldás | Állapot |
|---|-------|----------|---------|
| A | Nem minden gyakorlatnál volt kép, a lista zsúfolt | Lista nézet: mindig 56 dp kép (saját gyakorlatnak ikon), 2 soros név, 1 sor adat, nincs „Segédizmok” a sorban. Ha a leghosszabb szó nem fér ki, a gombok a sor alá kerülnek, szélsőséges esetben marad el a kép (nem törik a szó) | kódolva (CI) |
| B | Rács nézet | 2 oszlop (≥1,3 betűméretnél 1), nagy kép, ☆ bal felül, ⋮ jobb felül, kapszula jobb alul. A választás külön DataStore-ban (`exercise_library_view`), alapértelmezés a lista | kódolva (CI) |
| C | Start gomb: kör helyett csepp, szöveg nélkül | `ExerciseStartCapsule`: 46×32 dp (rács 42×28), 48 dp érintési terület; csere módban ⇄. Liquid témában üveg (perem+fény), minden más témában lapos főszín | kódolva (CI) |
| D | „140 gyakorlat” sor kikerül, váltó máshova | A lista/rács váltó az Izomtérkép/Felszerelés sorba került; a kereső rész alacsonyabb | kódolva (CI) |
| E | Alternatívák kiszorítják a listát | Egy soros, görgethető szűrők, oldalra görgethető kártyák 56 dp képpel, összecsukható fejléc | kódolva (CI) |
| F | Edzés kártya: Vezérlés és átadás összevonva; Folytatás alul | A kártyán egy [📱\|⌚] csempe (az aktív kiemelve, koppintásra átadás), nagyobb idő; „Szünet” felirat nincs. Szünetben a „Folytatás ▶” az alsó sorban (`active_resume_btn`) jelenik meg, és megnyomás után eltűnik | kódolva (CI) |
| G | Értesítésből „Leállítás” után az app szünetelve nyílt és végleges leállításra várt | A gomb a `stopRun()`-t hívta: csak a stopper checkpointja (szünet) és az értesítés eltávolítása, a befejezés megerősítése az appban kell. Most: **Szünet** gomb (csak szünet, az értesítés marad, `WorkoutNotificationActions.PAUSE_WORKOUT`), **Leállítás** = az app megnyílik a „Edzés befejezése” lapon (`finishWorkoutRequest`, egyszer fogyasztva); mentés/elvetés háttérből nem történik | kódolva (CI) |

Tesztek: `ExerciseLibraryViewModeTest` (alapérték, oszlopszám, tartós mentés, kép minden soron, gombméret, egy oszlop
nagy betűnél), `ExerciseLibraryCompactRegressionTest` (frissítve: nincs „Segédizmok” sor, a név legfeljebb 3 sor),
`HandoverBannerOnceTest` (Folytatás az alsó sávban), `StudioProgressUiRegressionTest` (átadás-csempe méretei változatlanok), `WorkoutNotificationActionsTest` (Szünet csak futáskor, a megerősítő lap kérése csak aktív edzésnél, egyszeri).

Nyitott: fizikai készülékteszt (liquid üveg kinézet, rács görgetés, kapszula célméret); a csere módban ⇄ csak ikon,
a leírás („Csere: név”) képernyőolvasónak marad.
