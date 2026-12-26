# TrainPilot 1.8.3 – mentés, visszaállítás, Coach-teszt

Verzió: **1.8.3** – telefon `288800`, Wear OS `288802` ([Play-szövegek](play-release-notes/1.8.3.md)). A javítások kódja a `3b2106a` commiton zöld a GitHub Actionsben (futás `51924457067`, 1934 teszt, 0 hiba, 0 kihagyás). A készülékes próba még hátravan.

| # | Hiba | Javítás | Teszt | Készülékes próba |
| --- | --- | --- | --- | --- |
| 1 | Az egészségnapló exportja csak a 18 MB-os méretet nézte, a visszaállítás viszont darabszámot is (100 000 rekord, 20 000 napi sor). Létrejöhetett visszaállíthatatlan mentés. | A darabszámkorlát megszűnt, mindkét irány ugyanazt a 18 MB-os korlátot használja. A korábban készült, emiatt elutasított mentések is visszaállíthatók. | `HealthRestoreRollbackRegressionTest` (20 001 napi sor) | – |
| 2 | Sikertelen vagy megszakadt visszaállítás után elveszett az újraszinkronizálásra váró napok listája. A teljes szinkron csak az utolsó 30 napot olvassa újra, ezért a régebbi napok hiányosak maradhattak. | A lista is bekerül a visszaállítási pontba. Az 1.8.2-vel vagy régebbivel megkezdett, félbemaradt visszaállításnál is megmarad, ha a csere még nem történt meg. | `HealthRestoreRollbackRegressionTest` | Megszakított visszaállítás, majd szinkron |
| 3 | A `WorkoutCoachAdviceRegressionTest` figyelő tesztje egyszer időtúllépett (`51624741408`, `error=true`). | Csak tesztizoláció: `BackgroundWatchRefresh` leállítja az előző tesztből maradt órás háttérfrissítést. Időtúllépéskor a teszt az aktív edzést is kiírja. | `WorkoutCoachAdviceRegressionTest` | – |

## A Coach-időtúllépés valószínű oka

- Az edzésmentés háttérben frissíti az óra kezdőlapját. Tesztben nincs órakapcsolat, ezért 1, majd 2 másodperc múlva újrapróbálja, és túléli az őt indító tesztet.
- A frissítés a folyamatszintű `ActiveWorkoutStore.snapshotFlow`-ba a saját, régi tesztjének edzését teszi. A Coach így más edzést lát, mint amit a teszt vár, és hibát jelez.
- A hibás futásban a mentés 16:32:10,1–10,7 között történt, a harmadik próba így 13,1–13,7-től esedékes. A Coach-figyelő tesztje 13,7-kor indult.
- A `51924457067` futás naplója szerint az edzésmentő teszt után valóban maradt futó frissítés, és a Coach-tesztosztály indulásakor is volt egy. Mindkettőt leállította a tesztizoláció.
- Az eredeti ütközés nincs megismételve, ezért az ok valószínű, nem bizonyított. Azt, hogy idegen edzésnél a Coach hibát jelez, majd a saját edzésnél magától helyreáll, teszt igazolja.
- Az alkalmazásban egyetlen edzéstároló van, ott a frissítés ugyanazt az edzést olvassa vissza. Éles kódot ezért nem kellett módosítani.
