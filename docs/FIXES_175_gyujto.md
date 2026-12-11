# 1.7.5 gyűjtő javítások

| # | Elem | Állapot |
|---|------|---------|
| A | A Coach „Mai javaslat gyakorlatonként” lista sorainak első betűi levágódtak (1.7.4 hiba: a nyomás-visszajelzés a tartalmat a 26 dp-s lágy sarokra vágta). Javítás: a tartalom a régi fix sugárra vágódik (`contentSafeShape`), csak a nyomás-árnyalat követi a teljes alakot; magasabb (>56 dp) széles elemek 25%-ot nőnek, csak kis széles elemek (≤56 dp) lesznek kapszulák; a `clip(SoftShape…)` helyek ugyanígy. Teszt: `SoftCornerContentRegressionTest` | kód kész, CI vár |
