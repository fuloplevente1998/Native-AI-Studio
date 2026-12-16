# FIXES 194 – gyűjtő (Programok oldal ablakzárás)

Forrás: felhasználói képernyőkép a 1.7.12-test580-ról (a kinyitott program cián kerete az „Új program" gomb alá lóg). Mockup: 3 változat, a felhasználó az 1.-et hagyta jóvá.

- A. Ok (kódból levezetett, eszközön nem mért): a kinyitott sor `border(1.5.dp, rim)` kerete a görgethető testen van, ami a fix sávok alatt is fut (`MeasuredScrollChrome`: a test teljes magasságú, a panel csak a sávok között); felül a fejléc takarja, alul a keskenyebb, 18 dp-s gomb nem.
- B. Javítás (1. változat): Liquid témán az egyetlen „Új program" művelet a lista-ablak záró eleme: teljes keretszélesség, felül nincs rés, alsó sarkok 26 dp (mint a fejléc), felső 10 dp, min. 54 dp magas. Lapos téma és a „Saját programok" csoport (két gomb) változatlan.
- C. „Gyakorlat hozzáadása": a gomb ikonja mellett a szövegből kikerült a „+" (HU/EN/DE/RO), nem duplázódik.
- Teszt: `Fixes194RegressionTest` (forrás-szerződés). A `UiUx219RegressionTest` lábléc-szélesség állítása változatlan marad.
- Készüléken NEM ellenőrzött: a keret eltűnik-e a gomb alatt minden Liquid témán és betűméretnél; ha a keret még látszik, a gomb mögé tömör alap kell (külön döntés).
