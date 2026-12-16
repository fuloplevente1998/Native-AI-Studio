# FIXES 194 – gyűjtő (Programok oldal ablakzárás)

Forrás: felhasználói képernyőkép a 1.7.12-test580-ról (a kinyitott program cián kerete az „Új program" gomb alá lóg). Mockup: 3 változat, a felhasználó az 1.-et hagyta jóvá.

- A. Ok (kódból levezetett, eszközön nem mért): a kinyitott sor `border(1.5.dp, rim)` kerete a görgethető testen van, ami a fix sávok alatt is fut (`MeasuredScrollChrome`: a test teljes magasságú, a panel csak a sávok között); felül a fejléc takarja, alul a keskenyebb, 18 dp-s gomb nem.
- B. Javítás (1. változat): Liquid témán az egyetlen „Új program" művelet a lista-ablak záró eleme: teljes keretszélesség, felül nincs rés, alsó sarkok 26 dp (mint a fejléc), felső 10 dp, min. 54 dp magas. Lapos téma és a „Saját programok" csoport (két gomb) változatlan.
- C. „Gyakorlat hozzáadása": a gomb ikonja mellett a szövegből kikerült a „+" (HU/EN/DE/RO), nem duplázódik.
- Teszt: `Fixes194RegressionTest` (forrás-szerződés). A `UiUx219RegressionTest` lábléc-szélesség állítása változatlan marad.
- Készüléken NEM ellenőrzött: a keret eltűnik-e a gomb alatt minden Liquid témán és betűméretnél; ha a keret még látszik, a gomb mögé tömör alap kell (külön döntés).

## Pótlás a test581 visszajelzés után (FIXES 195, külön PR)
- D. A kinyitott program kerete a test581-en is az „Új program" sáv alá lógott: az átlátszó üvegsáv alatt a görgethető test teljes magasságú. Javítás: a görgetési ablak az alsó sáv tetejénél véget ér (`padding(bottom = bottomBarInset)`), a keret laposan, a sávnál vágódik. A végi `Spacer(bottomBarInset)` kicserélve 4 dp-re.
- E. A törlés (kuka) gomb a szerkesztőben kerek maradt: az 56×48-as csempét a Material `IconButton` 40 dp-s körre vágta (a FIXES 192/193 csempéje így sosem látszott teljes alakban). Javítás: Liquid témán közvetlen, kattintható csempe (`SoftShape(14.dp)`, `Role.Button`, ugyanaz a teszt-azonosító), `IconButton` nélkül.
- Teszt: `Fixes194RegressionTest` két új állítása. Készüléken NEM ellenőrzött.
