# 1.7.7 gyűjtő – kerek ikon gombok, lágy sorok, Heti célok (`claude/fixes-1-7-8`)

Jóváhagyott mockup: m24–m27 (ikon-gomb 20 dp, sor 26 dp, szoros külső keret, tágas belső csempe).

- **A. Heti célok:** egy 26 dp-s keret, átlátszó fejléc, beállítás gomb `TrainPilotIconButtonShape`.
- **B. Ikon gombok:** `TrainPilotIconButtonShape` (20 dp, `SoftShape.kt`) a 48 dp-s négyzet gombokon (naptár hónapváltó 48 dp, ⋮ menük, kedvenc, törlés/vissza, pihenő nyíl, sorozatmenü, pipa, bezárás, izomtérkép idő-gomb). Nem teljes kör.
- **C. Nyomásfelületek:** 6–8 dp → `SoftShape(12.dp)`; a magasabb széles sorok növekedése 0,25 → 0,36 (72 dp-ig teljes 26 dp).
- **D. Térköz:** Test és fittség / Heti célok külső keret szoros (8×6 dp), belső csempe 10×9 dp; kártyák belső függőleges térköze +4–5 dp.
- Teszt: helyben nincs fordítás; CI-ban kell. Készüléken nem ellenőrzött.
