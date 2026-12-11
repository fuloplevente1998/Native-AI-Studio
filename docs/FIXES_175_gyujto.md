# 1.7.5 gyűjtő javítások

| # | Elem | Állapot |
|---|------|---------|
| A | A Coach „Mai javaslat gyakorlatonként” lista sorainak első betűi levágódtak (1.7.4 hiba: a nyomás-visszajelzés a tartalmat a 26 dp-s lágy sarokra vágta). Javítás: a tartalom a régi fix sugárra vágódik (`contentSafeShape`), csak a nyomás-árnyalat követi a teljes alakot; magasabb (>56 dp) széles elemek 25%-ot nőnek, csak kis széles elemek (≤56 dp) lesznek kapszulák; a `clip(SoftShape…)` helyek ugyanígy. Teszt: `SoftCornerContentRegressionTest` | kód kész, CI vár |

| B | Fejlődés: a „Fejlődési javaslat” lap magasabb (min. 380 dp), három lekerekített sor ikonnal (Egyensúly, Progresszió, Legutóbbi csúcs), a régi „•” felsorolás megszűnt | kód kész, CI vár; a lebegő 12 dp-s lap (m21/m22) nincs benne: a Material lap teljes szélességű marad |
| C | Coach: a lenyíló gyakorlat lassan (420 ms) nyílik, alatta a lista simán lejjebb csúszik; szöveg helyett csempék (súly, ismétlés, sorozat), előzmény-pontsor, HIT/mód chipek, kapszula „Gyakorlat részletei” gomb | kód kész, CI vár |
| D | Lenyíló menük (pl. Tervezési ritmus): 26 dp külső sarok, a kijelölés 6 dp-vel beljebb, a külső peremhez illő (koncentrikus) sarokkal; lapos témák menüi is 26 dp-sek | kód kész, CI vár |
