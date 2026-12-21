# 1.7.5 utáni gyűjtő (`claude/fixes-1-7-11`)

Visszajelzés az 1.7.5 APK-ról (Egészség, Heti célok):

- **A. Heti célok szekciók:** a cím feljebb, a cél-vonal nem lóg a keret aljára (alsó térköz 14 dp, a sáv 6 dp-vel beljebb).
- **B. Célok beállítása:** a heti edzésszám és napi lépéscél mezője kompakt (44 dp magas, 52/72 dp széles) a 56 dp-s Material mező helyett (`GoalNumberField`, tagek változatlanok).
- Teszt: helyben nincs fordítás; CI-ban kell. Készüléken nem ellenőrzött.
- **C. Gyakorlat részletek (mockup m28):** a név a fejlécben (nincs külön „Részletek” sor), kép 84/96 dp, Fő és Másodlagos izom egy sorban, „Alternatívák” rövid cím. Teszt: DeviceFollowup fejléc a gyakorlat nevére igazítva.
- **D. Munkamenet váltó (m29):** 136×52 dp kapszula, 6 dp hézag, aktív kiemelt; teszt az új méretre igazítva.
- **E. Edzés felület összefogó keret (m30):** a cím, gyakorlatsáv, gyakorlatnév és gombok egy 26 dp-s keretben (`activeWorkoutFrame`, 3 képernyőn). A globális váltósáv külön kártya marad a keret fölött (a sáv a rögzített fejlécben van).
- **F. Napi pulzus (Egészség):** az „Utolsó 7 nap” oszlopra koppintva a korábbi napra ugyanaz a 4 mezős táblázat és egy kisebb 24 órás grafikon jelenik meg (`PulseDayDetail`; hiányzó érték „—”). Teszt: `PulseDayDetailRegressionTest`.
