# FIXES 196 – Programok oldal: nyitott program jelölése és törlés gomb (B + D)

Mért bizonyíték alapján, nem feltételezésből. A CI a 1.7.13 kódjából lerenderelte a Programok oldalt
(393×852 dp, lapos és Liquid téma, `ProgramsPageDiagnosticJvmTest`):

- a kinyitott program kártyája **1273 dp** magas, a lista látható ablaka **674 dp**;
- a kártya köré rajzolt keret alsó éle ezért fizikailag nem fér a képernyőre, mindig elvágódik;
- a korábbi három javítás csak az elvágás helyét mozgatta, lezárni nem tudta;
- a törlés csempe az 1.7.13-ban már 56×48 dp (a kör-vágás megszűnt), de nem illett a Mégse/Mentés pirulákhoz.

## B – keret helyett háttér

`ProgramsListScreen.kt`: a kinyitott programról lekerül a `Modifier.border(...)`. A nyitott állapotot
erősebb háttérsáv jelöli (`glassStateTile(..., strong = true)`, lapos témán `.16f` alfa), az aktív program
a korábbi gyengébb árnyalatot tartja, így a két állapot továbbra is megkülönböztethető. Semmi nem tud kilógni.

## D – azonos magasságú pirula

`StudioProgramManagementControls.kt` (`compact = true`): a törlés gomb ugyanazt a pirula formát és
minimum 48 dp magasságot kapja, mint a mellette lévő Mégse/Mentés (`SoftShape(12.dp)` Liquid, `SoftShape(10.dp)`
lapos), csak keskenyebb (56 dp) és piros. A lapos téma is pirulát kap, nem Material `IconButton` kört.
A tesztcímke (`studio_program_remove_exercise_<id>`), a megerősítő párbeszéd és a törlés hívása változatlan.

## Tesztek

- `Fixes196RegressionTest` – a keret hiánya, a nyitott/aktív háttér különbsége, a pirula méretei és a megerősítés.
- `Fixes192RegressionTest` – a nyitott sor rim-állítása a jóváhagyott B döntés szerint háttér-állításra cserélve.
- `Fixes193RegressionTest`, `Fixes194RegressionTest` – a csempe méretállítása az új pirulára frissítve.

Adat, szinkron, ownership, aláíró és csomagnév érintetlen; ez kizárólag megjelenítés.
