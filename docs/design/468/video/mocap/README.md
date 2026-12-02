# Bicepszezés – videóalapú motion capture pilot

[**5,2 mp-es MP4-előnézet**](db-curl-pilot.mp4) · [Mozgásgörbék](db-curl-motion.json) · [Jelenetellenőrzés](db-curl-qa.json)

MP4: 512 × 384, 24 fps, 125 képkocka, H.264, 207065 bájt. SHA-256 `e0c280e233d59ff02703b6b444177ce2756630f83026fe66598a41a6bba538a7`.

## Mi működik

- A [CDC közkincsnek jelölt felvételén](https://commons.wikimedia.org/wiki/File:Muscle_Strengthening_at_Home_-_Bicep_Curls.webm) az egyidejű, két kézisúlyzós ismétlés mindkét karja látszik. A 49–54,25 mp-es részben 157/157 képkockán érvényes váll–könyök–csukló adat jött ki karonként, a lábfejek kívül esnek ezen a képkivágáson. A videó és a modell SHA-256 lenyomata a mozgásfájlban szerepel.
- A MediaPipe CPU-n becsülte a 3D ízületi pontokat. A két kar hajlítási görbéje külön maradt. A simítás, a hurokhatár illesztése, a törzs és a lábak rögzítése, a felkar pályája és a tenyér/súlyzó kapcsolata a Blender-jelenetben ellenőrzött beállítás.
- A [#481 közös rigje](https://github.com/fuloplevente1998/Native-AI-Studio/blob/9efdc7ae6/docs/design/468/video/pilot/shared/character-spec.md) és stúdiója adja a megjelenést. A petrol póló, a sötét rövidnadrág, a világos cipő és a rövid haj a képi referenciához igazodik. A 3D arc és az anyagok a stilizált pilotmodellből jönnek. A [gyári fotóhoz](../../stills/db-curl.webp) illesztett végleges karakter és az edzői ellenőrzés függőben van.
- A jelenet ellenőrzése mind a 125 képkockán lefutott. A becsült és az átvitt könyökszög eltérése legfeljebb 2,83°. A súlyzó középpontja az előírt csuklóhoz viszonyított pozíciót legfeljebb 0,02 mm eltéréssel követi. A képen végig elfér a figura és mindkét súlyzó. A kéz és a súlyzó felületi kontaktusa, a mozgás minősége és a látvány emberi felülvizsgálatra vár.
- Az eredeti felvétel képkockái, hangja és a szereplő arca nem kerültek az MP4-be. Csak az újrarenderelt TrainPilot-jelenet szerepel benne.

## Újrafuttatás

Forrás: [CDC / Wikimedia Commons, eredeti WebM](https://upload.wikimedia.org/wikipedia/commons/4/44/Muscle_Strengthening_at_Home_-_Bicep_Curls.webm). Modell: [MediaPipe Pose Landmarker Heavy, float16 v1](https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_heavy/float16/1/pose_landmarker_heavy.task). Feldolgozás: Python 3.12, MediaPipe 0.10.32, OpenCV 5.1.0, NumPy és SciPy. A Blender 4.3.2 bemenetei a `9efdc7ae6` commit `docs/design/468/video/pilot/shared/` mappájának `character.blend` és `studio.blend` fájljai.

A következő parancsok ebben a mappában futnak. A letöltött források és az ideiglenes fájlok a `work` mappába kerülnek.

```sh
python capture_pose.py work/curl-cdc.webm work/pose_landmarker_heavy.task work/pose.json \
  --start 47.8 --end 59.8 --crop 0.44 0.21 0.80 0.87
python curl_motion.py work/pose.json work/motion.json --start 49.0 --end 54.25
blender -b work/character.blend -t 2 --python-exit-code 1 --python build_curl_scene.py -- \
  work/studio.blend work/motion.json work/curl-scene.blend
blender -b work/curl-scene.blend -t 1 --python-exit-code 1 --python verify_curl_scene.py -- \
  work/motion.json work/qa.json
mkdir -p work/frames
blender -b work/curl-scene.blend -t 2 -o work/frames/ -a
ffmpeg -framerate 24 -start_number 1 -i work/frames/%04d.png \
  -vf hqdn3d=3:2:5:4 -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart -an work/db-curl-pilot.mp4
```

## További próbák

Az [ülő lábhajlítás](SEATED_LEG_CURL.md) a lábakból követett térdmozgást a gép közös, fix tengelyű görgőjére viszi át. A [fekvenyomás](BENCH_PRESS.md) két követett tárcsaagyból állítja elő egy merev rúd mozgását.

## #481 T-rudas evezés

A [V-fogantyús MuscleWiki bemutató](https://musclewiki.com/exercise/landmine-t-bar-rows) a helyes variáció vizuális referenciája. A konkrét felvételt feldolgozásra engedélyező licenc vagy letölthető eredeti nem igazolt. A Trainlike variációja ugyanezt a V-fogantyús gépbeállítást írja le. [Trainlike gyakorlat](https://trainlikeapp.com/exercises/bent-over-row-with-v-bar-machine) A Commons nyílt videója ennek a változatnak nem felel meg, a FLEX gyűjtemény pedig nem kereskedelmi licencet ad. [Commons gépes változat](https://commons.wikimedia.org/wiki/File:How_to_do_a_T-Bar_Row_in_strength_training_workouts.webm) · [FLEX](https://openreview.net/pdf?id=Fje6v8JnB0)

Pontos capture-bemenethez 2–3 ismétlés szükséges a hátul rögzített rúddal és V-fogantyúval. Az oldalnézet mutassa a hátsó forgáspontot, a tárcsát és a teljes testet. A háromnegyedes nézet mutassa mindkét kezet és a fogantyút. Ugyanahhoz a #481 jelenethez kapcsoljuk a mért mozgást, hogy a kézi jelölt és a videóalapú változat azonos kamerával legyen összehasonlítható.
