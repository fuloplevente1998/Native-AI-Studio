# 1.7.4 gyűjtő javítások

| # | Elem | Állapot |
|---|------|---------|
| A | App-szintű 26 dp lágy sarok: kártyák, csempék, sorozatsorok, beviteli mezők, ablakok és a vékony keretek ugyanazt a sarkot követik (`SoftShape`/`SoftCorner`; ~840 helyen cserélve, <10 dp érintetlen; Material ablakok: `TrainPilotShapes`) | kód kész, CI vár; kinézet készüléken nem ellenőrizve |
| B | Edzés közben az idő a sáv jobb oldalán, nagyobb (116×48 dp min.); az átadó tile kompakt marad | kód kész, CI vár |

Mockup: m19 (C változat, a felhasználó 26 dp-t kért). Nincs Room/DataStore/szinkron változás.

| C | Egységes oldalperem (m20): fejléc, fülek, kártyák, alcím, listapanel, gombsáv mind 12 dp; panelen belül 8 dp. Programok, Napló, Statisztika (korábban 6/18 dp keveredett) | kód kész, CI vár |
