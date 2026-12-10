# TrainPilot – aktuális átadás (2026-12-09)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## Állapot: 1.6.9 előkészítve (telefon `284400`, Wear `284402`), draft PR, nincs mergelve

- Alap: main `171e163d` (1.6.8: #526 Folytatás a kártyán, #527 AI-videók 2. kör, 39 klip).
- Ebben az ágban: AI-videók 3. kör, 4 klip (prisoner-squat, single-leg-squat, leg-extension, leg-curl).
  [Hibapontok](docs/FIXES_468_AI_VIDEOS_batch3.md); single-leg-squat és leg-curl ismert kisebb hibával, jóváhagyva.
- 1.6.8 óta a main-hez képest 88 gyakorlat videója új vagy javított (126-os Muse zip 54 újabb elfogadottja + korábbi 87-es zip, pushup, pseudo-planche, superman-hold, majd a 11 darabos maradék zip: dip, db-curl, db-front-squat, db-rdl, close-grip-bench, seated-calf-raise, leg-press-calf és a fej-levágott állóklipek újragenerált változata; a 17 ismert hibás és 5 romlott új változat – single-arm-db-ohp keret, lunge-jump nem ugrik, bird-dog, pushup, pseudo-planche – a régi klipet tartja). [Play szöveg](docs/play-release-notes/1.6.9.md),
  telefon és Wear külön, négy nyelven; a formátum a `scripts/publish_github_release.py` szerint ellenőrizve.
- Wear 1.6.9: páros kiadás, új órafunkció nincs.
- Play Console-on az utolsó ismert feltöltés: 1.6.7 (`284200`). Az 1.6.8 Play-feltöltése nem igazolt.

## Gyűjtő PR #529: alternatívák + „Az eszközeim” (draft, `claude/alternativak-csere`, CI zöld `1651c564`)

- Csere módban alternatívák (kép, szűrők), csere előtt megerősítés; gyakorlatlistában poszter-bélyegkép (csak ha elfér). Részletek: [FIXES](docs/FIXES_alternativak.md).
- „Az eszközeim”: Beállítások → „Felszerelésem” lap és a Gyakorlatkönyvtár „Felszerelés” gomb első opciója; az edzésprofil `gear`/`location` mezőjét írja (nincs új tábla). Csak az ismert eltérést rejti, ismeretlent nem.
- Független átnézés lefutott, 4 hiba javítva. Nyitott: a régi mentett tokenek (pl. „Teljes edzőterem”) chip nélkül szűrnek; a tervező még vesszős címkét ír.
- Fizikai ellenőrzés kell: 140 poszter görgetése, a lap 48 dp-s célok és a „Szerkesztés” a menüben.
- 3. kör (külön mockup): program-alternatívák, „A programban is” csere, „ismeretlen” címke a sorokon.

## Nyitott / következő

- CI zöld → merge main → aláírt APK+AAB (`build_aab=true`) csak kifejezett engedéllyel; 4 fájl ellenőrzése
  (verzió, signer, hash, nyers XML tesztszám).
- További AI-videó csomagok függőben (lásd a Muse átadókat); régi klip marad, ahol az új nem elfogadott.
  Új zip: klip + poszter + manifest, ugyanazzal a módszerrel; videót magamtól nem gyártok.
- Fizikai ellenőrzés órán: az edzésnézeti pill 30 dp-s érintési célja elég-e; ≈192 dp-s kijelzőn a pill nem fér ki.
- Instabil first-run `ComposeTimeout` tesztek (`FirstRunPlannerRegressionTest`, `NativeFirstLaunchGateRegressionTest`)
  szinte minden PR-on elbuknak; gyökérok-vizsgálat külön ágon, a felhasználó még nem döntött.
- Szabály: merge, build, Play csak kifejezett engedéllyel; kódolás jóváhagyott mockup után, egy közös CI-körrel.
