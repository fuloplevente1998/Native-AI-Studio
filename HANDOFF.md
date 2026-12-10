# TrainPilot – aktuális átadás (2026-12-09)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## Állapot: 1.7 beta előkészítve (telefon `284500`, Wear `284502`); #528, #529, #530 mainen

- Mind a 140 AI-videó kész (88 új/javított az 1.6.8 óta). [Play szöveg](docs/play-release-notes/1.7.md), [hibapontok](docs/FIXES_468_AI_VIDEOS_batch3.md).
- Wear 1.7: páros kiadás, új órafunkció nincs. Package és signer változatlan.
- Play Console jelenlegi verzió: 1.6.7 (`284200`, a felhasználó megerősítette). Az 1.7 Play-jegyzet az 1.6.7 óta minden újítást tartalmaz (74 videó, alternatívák, Felszerelésem, Folytatás a kártyán).

## Alternatívák + „Az eszközeim” (#529, mainen)

- Csere módban alternatívák (kép, szűrők), csere előtt megerősítés; gyakorlatlistában poszter-bélyegkép (csak ha elfér). Részletek: [FIXES](docs/FIXES_alternativak.md).
- „Az eszközeim”: Beállítások → „Felszerelésem” lap és a Gyakorlatkönyvtár „Felszerelés” gomb első opciója; az edzésprofil `gear`/`location` mezőjét írja (nincs új tábla). Csak az ismert eltérést rejti, ismeretlent nem.
- Független átnézés lefutott, 4 hiba javítva. Nyitott: a régi mentett tokenek (pl. „Teljes edzőterem”) chip nélkül szűrnek; a tervező még vesszős címkét ír.
- Fizikai ellenőrzés kell: 140 poszter görgetése, a lap 48 dp-s célok és a „Szerkesztés” a menüben.
- 3. kör (külön mockup): program-alternatívák, „A programban is” csere, „ismeretlen” címke a sorokon.

## Gyakorlatlista átalakítás (draft PR, CI vár)

- Lista/rács váltó (DataStore `exercise_library_view`), kapszula Indítás/Csere gomb (liquid: üveg, máshol lapos), 56 dp kép mindenhol, kompakt alternatívák, edzéskártyán [📱|⌚] csempe, alul Folytatás szünetben; értesítésben Szünet gomb, a Leállítás az appban a befejezés lapot nyitja. [FIXES](docs/FIXES_gyakorlatlista.md).
- Helyben nincs build; a CI-ban kell a fordítás és a tesztek. Fizikai ellenőrzés kell (liquid kinézet, rács, célméret).
- Függő: #534 (dátumos mentésnév) draft, zöld CI; a következő verzió (pl. 1.7.1) még nincs eldöntve.

## Nyitott / következő

- CI zöld → merge main → aláírt APK+AAB (`build_aab=true`) csak kifejezett engedéllyel; 4 fájl ellenőrzése
  (verzió, signer, hash, nyers XML tesztszám).
- AI-videó csomag nincs függőben; ha új klip jön: klip + poszter + manifest, ugyanazzal a módszerrel.
- Fizikai ellenőrzés órán: az edzésnézeti pill 30 dp-s érintési célja elég-e; ≈192 dp-s kijelzőn a pill nem fér ki.
- First-run `ComposeTimeout` flake megoldva (#530): a Google-kártya a lábléc elé szúródott, a tesztek most újragörgetnek.
- Szabály: merge, build, Play csak kifejezett engedéllyel; kódolás jóváhagyott mockup után, egy közös CI-körrel.

## Mentés dátumos fájlnévvel (draft PR, `claude/backup-dated-name`)

- A ZIP/JSON mentés javasolt neve `trainpilot-backup-ÉÉÉÉ-HH-NN_óó-pp.zip|json` (helyi idő), `BackupFileName`; az importálás a nevet nem használja. Teszt: `BackupFileNameTest`. CI vár, nincs verzióemelés.
