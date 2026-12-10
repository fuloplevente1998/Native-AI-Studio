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
| 4 | pushup – javított klip (a régi utolsó képkockája félig lent volt, a loop ugrott); új: 67 kocka, első≈utolsó | kód kész, CI vár |
| 5 | pseudo-planche-pushup – új AI-klip (2×1 pár, kettő azonos ciklus) | kód kész, CI vár |

| Gyakorlat | Képkocka | Klip (bájt) | Poszter (bájt) |
|-----------|---------:|------------:|---------------:|
| prisoner-squat | 67 | 63 599 | 7 226 |
| single-leg-squat | 64 | 66 895 | 7 812 |
| leg-extension | 51 | 60 100 | 15 458 |
| leg-curl | 50 | 58 729 | 14 276 |
| pushup | 67 | 88 059 | 10 142 |
| pseudo-planche-pushup | 94 | 96 155 | 8 418 |

Összesen 6 gyakorlat, 12 fájl; az `exercise-videos/` összesen 11 127 260 → 11 278 057 bájt (140 gyakorlat, 280 fájl). Más gyakorlat nem változott.
Az 1.6.8 óta új AI-videó: 39 (#527) + 5 új = 44 gyakorlat (a pushup csere). Verzió: 1.6.9 (telefon `284400`, Wear `284402`).

## Kiegészítés (87 elfogadott zip + superman-hold)
- 59 további elfogadott loop cserélve (87-es zip; db-curl és reverse-crunch kimarad: látható loopugrás, bird-dog: ismert hiba, a kéz összeolvad).
- superman-hold: 3 generálás is úszó karral bukott, ezért a take3 első (referencia) kockájából 48 kockás, légzésszerű (1,2 %) zoomos tartás-loop készült. Nem generált mozgás.
- bird-dog: a take2-ben a kamera elmozdul, a szünet kivágása nem lehetséges; új generálás kell.
- Az `exercise-videos/` változása a main-hez képest: 87 klip + poszter.

## Kiegészítés (126-os Muse zip, 2026-12-10)
- 54 elfogadott klip újabb változatra cserélve (sorrend: a zip `manifest.json` `status=accepted`; poszter = első kocka, manifest sha/bájt/kocka frissítve).
- A régi klip marad (az új változat gyengébb): `single-arm-db-ohp` (háttérben látszik a párnázott keret), `lunge-jump` (az új nem ugrik), `bird-dog` (kéz összeolvad, ismert hiba), `pushup` és `pseudo-planche-pushup` (a javított változat marad).
- A zip 17 „accepted-with-known-defect" klipje nem került be (a régi marad); 14 gyakorlat még hiányzik a zipből.
- Helyben javítva (nem generált mozgás): `running` (a panel keretének kivágása, 448→640 px, 87 kocka), `hollow-hold` (statikus tartás: első kocka 48 kockás, 1,2 %-os „légző" loop, a hintázás megszűnik). `prisoner-squat` kivágással sem javítható (álláskor kicsúszik a fej), regenerálandó.
- `reverse-crunch`: a régi (szürke Blender) klip helyett az új türkiz AI-loop (Muse 15-ös csomag; a csomag további 14 klipje bájtra azonos a repóban lévővel).
