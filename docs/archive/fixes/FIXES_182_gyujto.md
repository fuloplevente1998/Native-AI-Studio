# FIXES 182 – gyűjtő

- A. Program- és gyakorlat-lenyitás animáció: a program-kártya és a gyakorlat-kártya egymás mellett is animált méretet használt (animateContentSize + AnimatedVisibility rugós alapbeállítással), ezért akadozott. Most egyetlen animáció van (TrainPilotAnimatedDisclosure: 220 ms tween + fade), a gazdakártya csak követi az elrendezést.
- B. Program-gyakorlat szerkesztő kompakt (jóváhagyott mockup 1): négy mező egy sorban (Sorozat/Ism./Súly/Pihenő), a kiválasztott mezőhöz egy közös léptető, törlés ikon a Mégse/Mentés sorban, az eszköz neve a cím alatt. Mentett adat és mentési folyamat változatlan.
- C. A nap/B nap napválasztó gombok kapszula alakúak (az Alap/Saját programok fülekhez igazítva), nem szögletesek.
- D. Fejlődés oldal: három fül (Fejlődés | Fotók | Statisztika; EN Progress/Photos/Stats, DE Fortschritt/Fotos/Statistik, RO Progres/Foto/Statistici). A Fotók fül a meglévő fotógalériát nyitja; a Fotógaléria sor kikerült a Fejlődés oldalról (az oldal-testreszabás régi „photos” blokkja eltűnik). Fül-animáció (Liquid is) változatlan.
- E. Rövidebb címek: Izomterhelés / Muscle Load / Muskelbelastung / Încărcare musculară, „Átl. volumen”, rövidebb „Terhelés, nem fáradtság · Részletek” (a „nem fáradtság” kitétel marad, mind a 4 nyelven).
- F. Gyakorlat-részletek, izom-összegzés (A): egy sor „Kar · 3 sorozat”, nincs ismételt gyakorlatlista; a Statisztikán a teljes panel marad.
- G. Naplózott edzés szerkesztése (jóváhagyott mockup): egy gyakorlat = egy keret, a fejlécre koppintva összecsukható; a sorozat egy sűrű sor (szám, súly/ism./RIR, ✓ teljesítve, törlés), keskeny kijelzőn vagy nagy betűnél a régi kétsoros elrendezés. A mentés és az adatmodell változatlan.
