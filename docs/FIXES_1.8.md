# TrainPilot 1.8 – zárt teszt visszajelzései

| Forrás | Felület | Javaslat | Állapot |
| --- | --- | --- | --- |
| [CrisalynApps, 2026-12-21](https://github.com/fuloplevente1998/Native-AI-Studio/pull/605#issuecomment-7932885544) | Aktív gyakorlat értékelése | Fájdalom jelzésekor az alkalmazás kérdezzen rá a befejezésre. | [Jóváhagyásra váró látványterv](design/pain-stop/mockup.png) |

## Fájdalom jelzése edzés közben

A `StudioActiveWorkoutPresentation.kt` fájlban a `rememberExerciseFeedbackNext` bármely kiválasztott válasznál három másodperc után továbblép, ha üres a megjegyzés. Ez a fájdalomra is vonatkozik. A közvetlenül a gyakorlat alatt adott visszajelzésnél nincs ilyen időzítő, de ott sem jelenik meg kérdés.

A tervezett kérdés mindkét helyen csak új fájdalomjelzésre jelenik meg. Az edzésösszegzésben, a naplóban és az órán utólag adott értékelés nem indít új lezárást. A vázlat egy korábbi telefonos Compose-előnézeten mutatja a tervezett párbeszédablakot.

### Elfogadási próbák

- Erősítő, időzített és kétoldalas edzésben a fájdalomjelzés maradjon meg. A megjegyzés ne vesszen el.
- A felugró értékelésben normál szint után, a három másodperc letelte előtt válts fájdalomra. Hat másodperc elteltével is ugyanaz a gyakorlat maradjon aktív.
- A „Befejezés és összegzés” egyszer nyissa meg a meglévő összegzést. Ne mentsen vagy vessen el automatikusan. A mentés meglévő feltételei maradjanak érvényben.
- A „Vissza a gyakorlathoz”, a rendszer vissza gombja és a bezárás ne váltson gyakorlatot. A következő lépéshez külön felhasználói művelet kell.
- Gyakorlatváltás, edzéscsere, vezérlésátadás és mentés közben a korábbi kérdés ne vezérelhessen új állapotot. Ha az óra vezérel, maradjon meg a meglévő visszavételi folyamat.
- A rendes válaszok automatikus továbblépése, a megjegyzés és a válasz törlésének hatása változatlan. Az automatikus továbblépést a meglévő `StudioActiveFeedbackRegressionTest` vezérelhető tesztórájával ellenőrizzük.
