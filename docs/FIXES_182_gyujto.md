# FIXES 182 – gyűjtő

- A. Program- és gyakorlat-lenyitás animáció: a program-kártya és a gyakorlat-kártya egymás mellett is animált méretet használt (animateContentSize + AnimatedVisibility rugós alapbeállítással), ezért akadozott. Most egyetlen animáció van (TrainPilotAnimatedDisclosure: 220 ms tween + fade), a gazdakártya csak követi az elrendezést.
- B. Program-gyakorlat szerkesztő kompakt (jóváhagyott mockup 1): négy mező egy sorban (Sorozat/Ism./Súly/Pihenő), a kiválasztott mezőhöz egy közös léptető, törlés ikon a Mégse/Mentés sorban, az eszköz neve a cím alatt. Mentett adat és mentési folyamat változatlan.
- C. A nap/B nap napválasztó gombok kapszula alakúak (az Alap/Saját programok fülekhez igazítva), nem szögletesek.
