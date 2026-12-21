# FIXES 181 – gyűjtő

- A. Aktív edzésből a gyakorlatválasztó/részletek megnyitásakor az edzés nem szünetel azonnal: 60 mp türelmi idő, utána a szokásos szünet (más képernyőre lépéskor és GPS-edzésnél változatlan).
- B. ▶ videó gomb a csere-kártyákon (kártya 224 dp). C. Katalógus: barbell-good-morning magyar neve → „Csípőhajlítás rúddal (Good morning)”. Teszt: LookAroundPauseRegressionTest.
- D. Kétoldali időzített gyakorlat (Oldalsó plank): egy stopper, előbb bal, majd jobb oldal (A), opcionális automata oldalváltás (C: cél elérésekor rögzít, 5 mp átállás, jobb oldal indul; alapból KI). Mentett adat (bal/jobb mp) és a stopper-motor változatlan.
- E. Visszajelzés-sor egységesítve (`FeedbackLevelStrip`): 5 "térerő" szint (1 sáv = túl könnyű … 5 = túl nehéz) + külön ⚠️ Fájdalom, egy sor, a kiválasztott név alatta; edzés közben, összegzés-szerkesztőben és az összesítő visszajelzésnél is ugyanez; listajelvényen mini sávok. Mentett hat kulcs változatlan. Teszt: FeedbackLevelStripRegressionTest.
