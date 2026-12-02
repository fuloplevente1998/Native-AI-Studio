# Ülő lábhajlítás – motion capture pilot

[**MP4-előnézet**](seated-leg-curl-pilot.mp4) · [Mért mozgás](seated-leg-curl-motion.json) · [Jelenetellenőrzés](seated-leg-curl-qa.json)

MP4: 3,5 mp, 512 × 384, 24 fps, 84 képkocka, H.264, 291905 bájt. SHA-256 `5b5cac2c46a2a77c5a3897af18939bcfbac3fa6c2c8456ea693bc6c616660973`.

A `seated-leg-curl` gyakorlatban a sportoló mindkét lábbal hajtja a közös görgőt. A [gyári állókép](../../stills/seated-leg-curl.webp) az eszköz és a megjelenés referenciája. A rövid klip a #481 közös stilizált karakterét használja.

## Forrás és licenc

A mozgás forrása **Goulart, Leg Curls (sitting), wger #213**, licenc **CC BY-SA 4.0**. A felvételből a térdhajlítás mozgásgörbéjét nyertük ki. A görgő egy fix tengely körül követi ezt a mozgást, a jelenet a TrainPilot karakterével és a pilothoz modellezett géppel készült. A származtatott mozgásgörbe és MP4 **CC BY-SA 4.0** alatt elérhető. [Fájlonkénti licenc és szerző](https://wger.de/api/v2/video/213/) · [Eredeti videó](https://wger.de/media/exercise-video/366/b230ec0b-1c08-4578-9d27-7e7fd5ff6392.mp4) · [Licencszöveg](https://creativecommons.org/licenses/by-sa/4.0/)

## Átvitel és ellenőrzés

- A MediaPipe a 7,288–10,774 mp közötti ismétlés 210 forráskockáját vizsgálta. Az egyik térd 210/210, a másik 190/210 képkockán volt követhető. A két láb ugyanazt a merev görgőt mozgatja. Ahol mindkettő látható, az átlaguk adja a görbét. Takarásnál a látható térd vezérli a gép közös tengelyét.
- A capture-görbe 15,1–98,1° közötti térdhajlítást becsült. A Blenderben a medence és a comb stabil, a kezek a kapaszkodókon maradnak. A görgővel együtt a súlyok is emelkednek. A hurokhatáron rövid simítás illeszti az ismétlés két végét.
- A 84 képkockás geometriai ellenőrzésben a tengely helye végig azonos. A görgő kalibrált hátulsó lábszárkontaktusának eltérése a mintavonalon 0,05 mm alatt marad. A számított térdszög legnagyobb eltérése 2,07°. A test és az eszköz minden képkockán elfér. A modell ellenőrzése a virtuális gép geometriájára vonatkozik. Edzői ellenőrzés és a fotószerű karakter illesztése még hátravan.

## Újrafuttatás

A Python- és Blend-bemenetek a [bicepszezés-pilotnál](README.md#újrafuttatás) leírtakkal azonosak, a felvétel pedig a fenti wger MP4. Az alábbi parancsok ebben a mappában futnak.

```sh
python capture_pose.py work/leg-wger.mp4 work/pose_landmarker_heavy.task work/leg-pose.json \
  --start 2.0 --end 15.0 --crop .14 .03 .89 .96
python leg_curl_motion.py work/leg-pose.json work/leg-motion.json --start 7.28 --end 10.79
blender -b work/character.blend -t 2 --python-exit-code 1 --python build_leg_curl_scene.py -- \
  work/studio.blend work/leg-motion.json work/leg-curl-scene.blend
blender -b work/leg-curl-scene.blend -t 1 --python-exit-code 1 --python verify_leg_curl_scene.py -- \
  work/leg-motion.json work/leg-qa.json
mkdir -p work/leg-frames
blender -b work/leg-curl-scene.blend -t 2 -o work/leg-frames/ -a
ffmpeg -framerate 24 -start_number 1 -i work/leg-frames/%04d.png \
  -vf hqdn3d=3:2:5:4 -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart -an \
  -metadata comment="Derived from Goulart, wger video #213 (https://wger.de/api/v2/video/213/). CC BY-SA 4.0 https://creativecommons.org/licenses/by-sa/4.0/" \
  work/seated-leg-curl-pilot.mp4
```
