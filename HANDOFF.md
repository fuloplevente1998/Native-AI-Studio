# TrainPilot – aktuális átadás (2026-12-09)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd).

## Állapot: 1.6.7 (telefon `284200`, Wear `284202`), main `6e769dac`

- Play Console: a felhasználó szerint feltöltve (előző kiadás: `283800` / 1.6.3). [Play szöveg négy nyelven](docs/play-release-notes/1.6.7.md), telefon és Wear külön.
- GitHub Release: `v1.6.7-2842-6e769dacc7b8` (aláírási run 48299581413, signer SHA-1 `cd2da9ea…895193c`, package `com.TrainPilot.com` változatlan). A release workflow a `docs/play-release-notes/<verzió>.md` fájlt várja; hiányában bukik.
- Nyers JUnit XML az aláírt buildnél: 1512 teszt, 0 hiba.

## Ebben a körben mergelve

- #468 saját AI-gyakorlatvideók (75 klip; koppintás a képre → lejátszó; „Videó” elsődleges, „YouTube” másodlagos). [Hibapontok](docs/FIXES_468_AI_VIDEOS.md)
- #519/#520 Wear Átvétel/Átadás gombok, telefonon „Visszavétel”, átvétel után az óra azonnal folytat. Fizikailag igazolva.
- #522 óra edzésnézet: Átvétel/Átadás pill, overlay középső gomb, „♥ Mérés indul…” (kb. 7 mp), „– nincs jel”; a `WearHealthService` már nem írja vissza az „acquiring” állapotot friss érték mellé. [Hibapontok](docs/FIXES_watch_workout_handover_hr.md)
- #523 „Telefonra vár” alsó gomb felirata: „Vár”.
- #521 képernyőkép-eszközök: óra (valódi emulátor, 176/192/216 dp) és telefon (Robolectric). [Leírás](docs/WEAR_VISUAL_PREVIEW.md)

## Gyűjtő PR #529: alternatívák + „Az eszközeim” (draft, `claude/alternativak-csere`, CI zöld `1651c564`)

- Csere módban alternatívák (kép, szűrők), csere előtt megerősítés; gyakorlatlistában poszter-bélyegkép (csak ha elfér). Részletek: [FIXES](docs/FIXES_alternativak.md).
- „Az eszközeim”: Beállítások → „Felszerelésem” lap és a Gyakorlatkönyvtár „Felszerelés” gomb első opciója; az edzésprofil `gear`/`location` mezőjét írja (nincs új tábla). Csak az ismert eltérést rejti, ismeretlent nem.
- Független átnézés lefutott, 4 hiba javítva. Nyitott: a régi mentett tokenek (pl. „Teljes edzőterem”) chip nélkül szűrnek; a tervező még vesszős címkét ír.
- Fizikai ellenőrzés kell: 140 poszter görgetése, a lap 48 dp-s célok és a „Szerkesztés” a menüben.
- 3. kör (külön mockup): program-alternatívák, „A programban is” csere, „ismeretlen” címke a sorokon.

## Nyitott / következő

- Fizikai ellenőrzés órán: az edzésnézeti pill 30 dp-s érintési célja elég-e (a 48 dp-s szabály nem teljesül); ≈192 dp-s kijelzőn a pill nem fér ki, ott a menü/overlay a belépési pont; mikor jön az első pulzusérték.
- Az AI-videókból 75 / 140 kész. Hibás, nem csomagolt: bird-dog, close-grip-bench, db-shrug, hanging-leg-raise, hollow-hold (régi klip marad). Új zip: klip + poszter + manifest, ugyanúgy; videót magamtól nem gyártok.
- Instabil first-run `ComposeTimeout` tesztek (`FirstRunPlannerRegressionTest`, `NativeFirstLaunchGateRegressionTest`) szinte minden PR-on elbuknak; gyökérok-vizsgálat külön ágon, a felhasználó még nem döntött.
- Szabály: merge, build, Play csak kifejezett engedéllyel; kódolás jóváhagyott mockup után, egy közös CI-körrel.
