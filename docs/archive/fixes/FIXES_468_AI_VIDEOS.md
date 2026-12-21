# #468 saját AI-gyakorlatvideók (gyűjtő, 1.6.7 marad)

| # | Változás | Állapot |
|---|----------|---------|
| 1 | 75 gyakorlat klipje (`exercise-videos/<id>/clip.mp4`) az új AI-klipre cserélve, `poster.webp` az első képkockából (640×640); manifest hash/bájt/képkocka frissítve | kód kész, CI vár |
| 2 | A hiányzó klipeknél marad a régi Blender-klip (a többi 65) | marad |
| 3 | Lejátszó képaránya klipenként (poszter mérete), nem fix 784×576 | kész |
| 4 | Részletek: az álló mozdulatminta-kép koppintásra megnyitja a lejátszót (mint a „Videó” gomb) | kész |
| 5 | „Videó” gomb elsődleges (teli), „YouTube” másodlagos (kisebb, körvonalas); a YouTube a YouTube-appban/böngészőben nyílik, nem beágyazva | kész |
| 6 | Lejátszóban Videó/YouTube fül helyett egy „Megnyitás a YouTube-ban ↗” gomb | kész |
| 7 | Óra: Átvétel/Átadás gombok, azonos dizájn – külön lépés, jóváhagyott mockup alapján | nyitva |

A 3254d6fb zip 75 elfogadott klipet tartalmaz (a hibás bird-dog, close-grip-bench, db-shrug, hanging-leg-raise, hollow-hold nincs benne: ezek a korábbi klipet tartják). Új klipek érkezésekor: csere ugyanígy (klip + poszter + manifest). Nincs verzióemelés.
