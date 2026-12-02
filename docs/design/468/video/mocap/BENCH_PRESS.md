# Fekvenyomás rúddal – videóalapú mozgáspróba

[**MP4-előnézet**](bench-press-pilot.mp4) · [Követett rúdmozgás](bench-press-motion.json) · [Jelenetellenőrzés](bench-press-qa.json)

MP4: 3,375 mp, 512 × 384, 24 fps, 81 képkocka, H.264, 324455 bájt. SHA-256 `b8ed1b28766c06d37a095b319c8dee0dfd8a0086e721c6091be980cb71f9c9fa`.

A `bench-press` a #481 közös stilizált sportolóját használja egységes stúdióban. A [gyári állókép](../../stills/bench-press.webp) a testhelyzet és a megjelenés referenciája.

## Forrás és licenc

**FitnessScape, „Bench press – exercise demonstration video”, CC BY 3.0.** A Wikimedia Commons fájljából az 1,433–4,800 mp közötti ismétlést követtem. Az átdolgozás a mért rúdmagasságot a TrainPilot saját karakterére és padjára alkalmazza. Az eredeti képi anyag és hang nincs az előnézetben. [Forrás, szerző és licencjelölés](https://commons.wikimedia.org/wiki/File:Bench_press_-_exercise_demonstration_video.webm) · [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)

## Átvitel és ellenőrzés

- A fix kamerás klip **102 képkockáján külön követtem a két tárcsaagyat**. A két függőleges görbe korrelációja 0,989. A két pályából simított, normalizált magassággörbe készült, a hurokhatáron rövid illesztéssel.
- A mért görbe az ismétlés időzítését és függőleges pályájának alakját vezérli. A fizikai emelési magasság és a mellkastól a váll fölé tartó pálya a virtuális padhoz és a righez igazított beállítás. A váll–könyök–csukló lánc mindkét oldalon ugyanazon merev rúd külön fogáspontját követi.
- A jelenet ellenőrzése mind a **81 képkockán** lefutott. A lábak talajon maradtak, a két számított fogáspont legfeljebb 0,011 mm-t tért el a rúdtól, a hát és a csípő két mintavonalán legfeljebb 3 mm volt az eltérés a padtól. A rúd legalacsonyabban 4,3 mm-rel a mellkas felszíne fölé ért. A rúd és a biztonsági karok között a jelenetben végig maradt hely. Az edzői és vizuális elfogadás függőben van.

## Újrafuttatás

A Python- és Blend-bemenetek a [bicepszezés-pilotnál](README.md#újrafuttatás) leírtakkal azonosak. A forrásfájl a [Commons eredeti WebM-je](https://upload.wikimedia.org/wikipedia/commons/d/df/Bench_press_-_exercise_demonstration_video.webm). Az alábbi parancsok ebben a mappában futnak.

```sh
python bench_press_motion.py work/bench-commons.webm work/bench-motion.json --start 1.43 --end 4.83
blender -b work/character.blend -t 2 --python-exit-code 1 --python build_bench_press_scene.py -- \
  work/studio.blend work/bench-motion.json work/bench-scene.blend
blender -b work/bench-scene.blend -t 1 --python-exit-code 1 --python verify_bench_press_scene.py -- \
  work/bench-motion.json work/bench-qa.json
mkdir -p work/bench-frames
blender -b work/bench-scene.blend -t 2 -o work/bench-frames/ -a
ffmpeg -framerate 24 -start_number 1 -i work/bench-frames/%04d.png \
  -vf hqdn3d=3:2:5:4 -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart -an \
  -metadata comment="Motion adapted from FitnessScape (https://commons.wikimedia.org/wiki/File:Bench_press_-_exercise_demonstration_video.webm), CC BY 3.0 https://creativecommons.org/licenses/by/3.0/" \
  work/bench-press-pilot.mp4
```
