# TrainPilot – két saját, kézzel animált rudas bemutató

A [#468 gyakorlatvideók](https://github.com/fuloplevente1998/Native-AI-Studio/issues/468) kézzel animált próbái. A testhelyzet és a megjelenés referenciája a TrainPilot két saját állóképe. A [közös #481 karaktert és stúdiót](https://github.com/fuloplevente1998/Native-AI-Studio/blob/9efdc7ae6/docs/design/468/video/pilot/shared/assets-lock.json) használjuk, az eszközök a Blender-jelenetekben készülnek. A mozgásokat a [kézzel beállított kulcspózok](poses.py) adják. A renderelés bemenete a saját rig, stúdió és kulcspóz.

| Gyakorlat | Rövid videó | Ellenőrzés |
| --- | --- | --- |
| [Bicepszhajlítás kétkezes rúddal](../../stills/barbell-curl.webp) | [MP4](barbell-curl.mp4) | A két fogás távolsága állandó. A rúd a comb és a törzs előtt marad a mért középső szakaszon. [96 képkocka](barbell-curl-qa.json) |
| [Szűk fogású fekvenyomás](../../stills/close-grip-bench.webp) | [MP4](close-grip-bench.mp4) | A rig fogásszélessége 430 mm. A szűkebb fogásnál a könyök a törzshöz közelebb halad. Ellenőrizve a két fogáspont, a talp, a pad, a mellkas és a biztonsági karok helyzete. [96 képkocka](close-grip-bench-qa.json) |

Mindkét klip 4 mp, 512 × 384, 24 fps, néma H.264. A jelenlegi sorozathoz a felhasználó a közös stilizált modellt választotta, azonos ruhával és stúdióval. A fotószerű karakter illesztését későbbre halasztjuk. A mozdulatok, fogások és eszközpályák szakmai elfogadása külön lépés.

## Újrafuttatás

Blender 4.3.2 és FFmpeg. A `work/character.blend` és a `work/studio.blend` a #481 `9efdc7ae6` commitjának `docs/design/468/video/pilot/shared/` mappájából származik. A parancsok ebből a mappából futnak.

```sh
blender -b work/character.blend -t 2 --python-exit-code 1 --python build_barbell_curl.py -- \
  work/studio.blend work/barbell-curl.blend work/barbell-curl-qa.json
blender -b work/character.blend -t 2 --python-exit-code 1 --python build_close_grip.py -- \
  work/studio.blend work/close-grip-bench.blend
blender -b work/close-grip-bench.blend -t 1 --python-exit-code 1 --python verify_close_grip.py -- \
  work/close-grip-bench-qa.json
for exercise in barbell-curl close-grip-bench; do
  mkdir -p "work/$exercise"
  blender -b "work/$exercise.blend" -t 2 -o "work/$exercise/" -a
  ffmpeg -framerate 24 -start_number 1 -i "work/$exercise/%04d.png" \
    -vf hqdn3d=3:2:5:4 -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart -an \
    "work/$exercise.mp4"
done
```

## Párhuzamos munkák

Ezen az ágon a `barbell-curl` és `close-grip-bench` készül. A Claude helyi ágain futó négy csoport az átadott képernyőkép alapján lefoglalt.

| Ág | Gyakorlat-ID-k |
| --- | --- |
| `handkey/cable` | `lat-pulldown`, `seated-cable-row`, `cable-triceps`, `cable-curl`, `cable-fly` |
| `handkey/band` | `band-row`, `band-lat-pulldown`, `band-chest-press`, `band-face-pull`, `band-biceps-curl` |
| `handkey/dbpress` | `db-floor-press`, `db-bench-press`, `incline-db-press`, `db-ohp`, `hammer-curl` |
| `handkey/dbraise` | `lateral-raise`, `db-front-raise`, `db-reverse-fly`, `chest-supported-db-row`, `concentration-curl` |

A következő munkák mozgáscsaládonként saját ágat és előre kiosztott gyakorlat-ID-kat kaphatnak. A karakter és a stúdió azonos bemeneti verziója közös. Az integrátor egyesíti a kész videókat és a közös manifestet.
