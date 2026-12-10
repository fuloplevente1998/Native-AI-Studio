# 1.7.2 gyűjtő javítások

| # | Elem | Állapot |
|---|------|---------|
| A | Gyakorlatlista: „Felszerelés”/„Izomtérkép” chip egy soros, kisebb ikon–szöveg térköz (A1) | kód kész, CI vár |
| B | Gyakorlat részletei: összecsukható „Alternatívák” (B2), alapból zárt; koppintás az adott gyakorlat részleteit nyitja. „Csere erre” edzés közben még nincs | kód kész, CI vár |
| C | Képernyőkatalógus CI-ben: 5 képernyő × 4 nyelv × betűméret (1,0/1,3/1,6 lapos; 1,0 liquid), PNG + jelzők (szó eltörik, levágott szöveg, <48 dp cél); nem kapu | kód kész, workflow_dispatch-csel futtatható |
| D | Sorozatsorok oszlopfejléccel (S2): címke egyszer a fejlécben, 56 dp-s sorok; szűk kártyán / nagy betűnél a sorok megtartják a címkét. A kész sor marad zöld (meglévő jelentés), nem sárga | kód kész, CI vár |
| F | Fejléc ✎ gomb a TrainPilot felirat mellett: az éppen nyitott oldal testreszabását aktiválja (Kezdőlap/Edzés/Fejlődés/Egészség); máshol halvány, koppintásra rövid üzenet. A lap alsó „Testreszabás” gombja ilyenkor elmarad | kód kész, CI vár; liquid kinézet készüléken nem ellenőrzött |
| G | Fő navigáció helye választható (Beállítások → „Fő navigáció helye”, alap: felül); alul külön fülsáv. Saját DataStore (`nav_bar_position`), a mentés/szinkron séma nem változik | kód kész, CI vár; liquid kinézet készüléken nem ellenőrzött |
| E | Oldal testreszabása: Edzés, Kezdőlap, Fejlődés, Egészség már rendelkezik vele; Napló és Coach nem blokkos; alsó dock/kártyák koncepciója (m14) nincs jóváhagyva | nem része az 1.7.2-nek |

Szabály: nincs tesztgyengítés; a váltógomb 48 dp-s célja marad (ExerciseLibraryViewModeTest).
