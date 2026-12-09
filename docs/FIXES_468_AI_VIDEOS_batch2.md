# #468 AI-gyakorlatvideók – 2. csomag (1.6.8 marad, nincs verzióemelés)

Csere ugyanúgy, mint a #518-ban: `exercise-videos/<id>/clip.mp4` (forrás változatlanul: 640×640, H.264 High,
24 fps, hang nélkül, faststart – nem kellett újrakódolni), `poster.webp` = első képkocka
(`ffmpeg -frames:v 1 -c:v libwebp -quality 80`, bitre azonos a korábbi poszterekkel), manifest
`frames` (`ffprobe -count_frames`), `clip`/`poster` sha256 + bájt frissítve.

| # | Változás | Állapot |
|---|----------|---------|
| 1 | 34 elfogadott klip: arnold-press, back-extension-45, band-lat-pulldown, bench-press, bodyweight-squat, box-jump, cable-curl, cable-triceps, chinup, close-grip-bench, db-curl, db-floor-press, db-front-squat, db-ohp, db-rdl, db-reverse-fly, db-squat, db-triceps-kickback, diamond-pushup, dip, glute-bridge, goblet-squat, hollow-hold, incline-bench-press, incline-db-press, incline-pushup, inline-skating, inverted-row, jogging, kb-clean, kb-goblet-squat, kb-reverse-lunge, kb-row, lat-pulldown | kód kész, CI vár |
| 2 | 5 klip kisebb ismert hibával, felhasználói jóváhagyással: jumping-jacks, lateral-lunge, kb-halo, kb-deadlift, barbell-good-morning | kód kész, CI vár |
| 3 | Régi klip marad (az új nem elfogadott): archer-pushup, bird-dog, barbell-row, bear-crawl, hanging-leg-raise, db-shrug | marad |

Összesen 39 gyakorlat, 78 fájl; a 39 gyakorlat klip+poszter mérete 2 856 336 → 3 454 162 bájt,
az `exercise-videos/` összesen 10 529 434 → 11 127 260 bájt (140 gyakorlat, 280 fájl). Más gyakorlat nem változott.
