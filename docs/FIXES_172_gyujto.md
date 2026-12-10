# 1.7.2 gyűjtő javítások

| # | Elem | Állapot |
|---|------|---------|
| A | Gyakorlatlista: „Felszerelés”/„Izomtérkép” chip egy soros, kisebb ikon–szöveg térköz (A1) | kód kész, CI vár |
| B | Gyakorlat részletei: összecsukható „Alternatívák” (B2), alapból zárt; koppintás az adott gyakorlat részleteit nyitja. „Csere erre” edzés közben még nincs | kód kész, CI vár |
| C | Képernyőkatalógus CI-ben: 5 képernyő × 4 nyelv × betűméret (1,0/1,3/1,6 lapos; 1,0 liquid), PNG + jelzők (szó eltörik, levágott szöveg, <48 dp cél); nem kapu | kód kész, workflow_dispatch-csel futtatható |
| D | Sorozatsorok oszlopfejléccel (S2): címke egyszer a fejlécben, 56 dp-s sorok; szűk kártyán / nagy betűnél a sorok megtartják a címkét. A kész sor marad zöld (meglévő jelentés), nem sárga | kód kész, CI vár |
| E | Oldal testreszabása: Edzés, Kezdőlap, Fejlődés, Egészség már rendelkezik vele; Napló (egy lapos lista) és Coach (rögzített felső + külön görgetett lista) nem blokkos, ezekhez külön koncepció/mockup kell | döntésre vár |

Szabály: nincs tesztgyengítés; a váltógomb 48 dp-s célja marad (ExerciseLibraryViewModeTest).
