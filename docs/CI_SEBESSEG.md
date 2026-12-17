# CI és aláírás gyorsítás (mért alapon)

Kiindulás (2026-12-16, merge → aláírt APK ≈ 15 perc):

| Lépés | Idő | Kritikus út |
| --- | --- | --- |
| Main CI | 6:28 | `phone-a` shard 6:02 (ebből teszt 181 s, a többi fordítás) |
| Aláírás | 7:00 | `Signed release (app)` 5:47 (APK **és** AAB) + párellenőrzés ~50 s |
| Release | ~1:00 | – |

A `wear-shared` shard csak 1:53 volt, a `phone-b` 5:40 – a telefonos shardok vitték az időt.
Az aláírásban a `phone-a/phone-b/wear-shared` ugyanazokat a teszteket futtatta újra ugyanazon a SHA-n.

## 1. Harmadik telefon-shard

`scripts/ci_phone_test_shard_c.txt`: a `phone-a` tíz leglassabb osztálya (a 49841618174 futás valódi
XML-időiből, ~95 s). A `phone-a` mostantól a B és C komplementere, így a telefonos tesztidő három
részre oszlik (A ~86 s, B ~119 s, C ~95 s). Egyetlen teszt sem esik ki: az összesítő (`assemble_jvm_shards.py`)
továbbra is megköveteli mindhárom manifest pontos egyezését és a diszjunktságot.

## 2. Teszt-buildnél nincs AAB

A `release-source` kiolvassa a telefon `versionName` értékét. Ha az `-test`-et tartalmaz (készülékteszt,
ami sosem megy Play Console-ba), a `build_aab` hamis lesz, így a `Signed release (app)` csak APK-t épít.
Rendes kiadásnál (pl. `1.7.14`) változatlanul épül az APK + AAB pár.

## 3. Az aláírás nem ismétli meg a teszteket az automata úton

A `workflow_run` útvonalon a `release-source` job-onként ellenőrzi, hogy ugyanezen a SHA-n a teljes main CI
(mindhárom-négy shard, nyers XML ellenőrzés, mindkét R8 és a DEX) sikeres volt, és hogy a main feje még ez a SHA.
Ezért a `Signed-source JVM regressions` + `Full JVM regressions` jobok ott kimaradnak – kézi `workflow_dispatch`
esetén, ahol nincs ilyen bizonyíték, változatlanul lefutnak. A `publish` csak akkor fut, ha az aláírt pár
ellenőrzése sikeres és a teszt-kapu sikeres vagy kihagyott.

Nincs tesztgyengítés: ugyanazok a tesztek futnak, csak nem kétszer ugyanarra a forrásra.

## Teszt-verziónév és a GitHub Release

Ha a `versionName` `-test...` vegzodest kap, az alairo futas szandekosan csak APK-part keszit,
AAB-t nem. Ilyenkor a GitHub Release munkafolyamat nem tud negy fajlos kiadast kozzetenni, ezért
`workflow_run` inditasnal megjegyzest ir es kilep (nem bukik el). Kezi `workflow_dispatch`
inditasnal tovabbra is hibat dob, mert ott a kiadas keresese szandekos.
