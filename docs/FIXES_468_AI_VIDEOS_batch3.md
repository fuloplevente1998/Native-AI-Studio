# #468 AI-gyakorlatvideók – 3. csomag (1.6.9)

Csere ugyanúgy, mint a #527-ben: `exercise-videos/<id>/clip.mp4` (forrás változatlanul: 640×640, H.264 High,
24 fps, yuv420p, hang nélkül, faststart – nem kellett újrakódolni), `poster.webp` = első képkocka
(`ffmpeg -frames:v 1 -c:v libwebp -quality 80`), manifest `frames` (`ffprobe -count_frames`),
`clip`/`poster` sha256 + bájt frissítve.

| # | Változás | Állapot |
|---|----------|---------|
| 1 | 2 elfogadott klip: prisoner-squat, leg-extension | kód kész, CI vár |
| 2 | single-leg-squat – ismert hiba, felhasználói jóváhagyással: a felső ponton két lábon áll és elengedi a dobozt (részleges egylábas mozgás) | kód kész, CI vár |
| 3 | leg-curl – ismert hiba, felhasználói jóváhagyással: a cipő a jobb képszélhez ér | kód kész, CI vár |

| Gyakorlat | Képkocka | Klip (bájt) | Poszter (bájt) |
|-----------|---------:|------------:|---------------:|
| prisoner-squat | 67 | 63 599 | 7 226 |
| single-leg-squat | 64 | 66 895 | 7 812 |
| leg-extension | 51 | 60 100 | 15 458 |
| leg-curl | 50 | 58 729 | 14 276 |

Összesen 4 gyakorlat, 8 fájl; a 4 gyakorlat klip+poszter mérete 205 143 → 294 095 bájt,
az `exercise-videos/` összesen 11 127 260 → 11 216 212 bájt (140 gyakorlat, 280 fájl). Más gyakorlat nem változott.
Az 1.6.8 óta új AI-videó: 39 (#527) + 4 = 43 gyakorlat. Verzió: 1.6.9 (telefon `284400`, Wear `284402`).
