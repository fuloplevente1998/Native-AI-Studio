# Alternatív gyakorlatok (csere mód) + képes gyakorlatlista

Jóváhagyott mockup (2026-12-10): gyakorlat nevére koppintás → új Gyakorlatválasztó, tetején alternatívák, a lista sorai kis képpel.

| # | Változás | Állapot |
|---|----------|---------|
| 1 | Csere módban a Gyakorlatválasztó tetején „Alternatívák ehhez: …" sor: ugyanaz az izom / eszköz nélkül / azonos eszköz szűrő, kártya poszterrel, névvel, eszközzel | kód kész, CI vár |
| 2 | A gyakorlatlista sorai (könyvtár, gyors edzés, csere) 48 dp poszter-bélyeggel; saját gyakorlatnál ikon. A kép csak akkor jelenik meg, ha nem rontja el a kompakt sort: nagy betűméretnél (≥1,3), vagy ha a kép miatt a rövid cím és a gombok már nem férnének egy sorba, elmarad | kód kész, CI vár |
| 3 | Csere megerősítés (lap): csak ebben az edzésben cserél; a program és a mentett edzések nem változnak; a már rögzített sorozatok az eredeti gyakorlatnál maradnak a naplóban | kód kész, CI vár |

## Szabályok
- Az ajánlás csak katalógus-adatból számol (fő izom `catalogMuscleKeys[0]`, eszköz, idő/ismétlés típus). Nincs kitalált nehézség („könnyebb/nehezebb"), a mockup „Kíméletes" és „Az eszközeim" szűrője nem épült be, mert nincs rá adat.
- Idő alapú és ismétlés alapú gyakorlat nem keveredik; a jelenlegi és az edzésben már szereplő gyakorlat kimarad.
- A csere a meglévő `switchCurrentActiveExercise` útvonalat használja (nincs új írási út). A régi gyakorlat súlyai nem másolódnak át az újra.
- Hiányzó fő izom → nincs alternatíva (nem találgatunk).

## Nem része ennek a körnek (2. kör)
- „A programban is" csere és alternatív program (másolatként): külön mockup és program-szerkesztő érintés kell.
- Szűrő „Az eszközeim": nincs felhasználói felszerelés-profil.

## Tesztek
- Új: `ExerciseAlternativesTest` (ajánlás-szabályok, szűrők, nincs találgatás, megerősítés előtt nincs csere, csak csere módban látszik).
- Módosított: `Collector2772UiRegressionTest` (csere megerősítés után indul), `UiUx219RegressionTest` (csak a megjegyzés: ezen a szélességen a kép nem fér el). A kompakt elrendezés tesztjei (`ExerciseLibraryCompactRegressionTest`) változatlanok és szigorúak maradnak.
- Új: kép csak akkor van, ha elfér (`rowsShowAPosterThumbnailOnlyWhenThereIsRoom`).
- Fizikai ellenőrzés kell: a 140 poszter görgetése lassabb telefonon is sima-e (kis felbontású, gyorsítótárazott dekódolás).
