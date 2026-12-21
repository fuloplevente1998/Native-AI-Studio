# 1.7.6 gyűjtő (verzióemelés nélküli build)

| # | Elem | Állapot |
|---|------|---------|
| A | Fejlődési javaslat lap lebegő: 12 dp oldalperem és alsó margó, 26 dp sarok minden oldalon (`floating` a `TrainPilotScreenSheet`/`TrainPilotModalBottomSheet`-ben; csak ez a lap használja) | kód kész, CI vár; a lebegő elrendezés készüléken nem ellenőrzött (Material lap + modifier padding) |
| B | Lenyíló menük és panelek peremhez illő sarka mindenhol: a Material `extraSmall` alakja lágy (menük a tervezőben, naptárban, profilban, GPS-ben stb.), a fix sugarú `TrainPilotPanel` is lágy; a menüsorok kijelölése már koncentrikus (1.7.5) | kód kész, CI vár |
