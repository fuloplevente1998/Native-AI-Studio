# FIXES 179 – gyűjtő (1.7.5-test sorozat)

- A. Pulzus napi részlet: a nap grafikonja a 7 napos oszlopok alá kerül (56 dp), a dupla dátumcímsor elmarad, a négy érték alatta.
- B. Maradék szögletes gombok/nyomási felületek (6–8 dp) → 12 dp lágy sarok (Naptár, Edzés, Home, Coach, Beállítások, Napló, aktív edzés vezérlők, videó gomb, törlés gomb, Haladás).
- Nincs adat-, szinkron- vagy aláírás-változás.
- C. Sorozatkártya: belső tér 4/6 → 10/8 dp, mezők belső oldalsó tér 8 dp (nagy betűméretnél a szöveg a kerethez ért; CI képernyőkatalógus alapján).
- D. Egészség > Heti célok összecsukva = kezdőlapi kis nézet (két célsáv + beállító gomb); kinyitva a részletes panel változatlan. Collector2786 teszt: összecsukva a sávok látszanak (jóváhagyott dizájnváltás).
- E. Home Gyors edzés kártya: tartalom függőlegesen középen. Heti célok kis nézet: fontScale ≥ 1,3 esetén a két sáv egymás alatt (nincs levágott felirat).
