# TrainPilot – aktuális átadás (2026-12-21)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd; a 2026-12-21 előtti teljes HANDOFF: [HANDOFF_2026-12-21_elozmeny.md](docs/archive/HANDOFF_2026-12-21_elozmeny.md), az 1.7.13 részletei: [HANDOFF_2026-12-17_elozmeny.md](docs/archive/HANDOFF_2026-12-17_elozmeny.md), az 1.7.12 részletei: [HANDOFF_2026-12-16_elozmeny.md](docs/archive/HANDOFF_2026-12-16_elozmeny.md), korábbiak: [HANDOFF_2026-12-15_elozmeny.md](docs/archive/HANDOFF_2026-12-15_elozmeny.md)).

## TrainPilot 1.8 – telefon 288500, Wear OS 288502 (aktív)
- A #610, #611, #612 és #613 a main ágba került (`59120905`). A [Play-szövegek](docs/play-release-notes/1.8.md) elkészültek, a CI mind a 8 feladata zöld (`50852803628`), és az aláírt csomagpár megjelent a `v1.8-2885-591209055c83` GitHub Release-ben (mindkét APK + AAB).
- A kiadás a Play Console zárt teszt sávjain (telefon Alpha, Wear OS Beta) 2026-12-21 19:15 óta **aktív**, 173 országban.
- A `288500/288502` APK-k 16 KB oldaligazítása újramérve (`scripts/verify_native_page_alignment.py`): minden 64 bites .so PT_LOAD igazítása 16384, a tömörítetlen ZIP-kezdetek rendben — **megfelel**. (Az AAB-ból a Play által generált APK-k és a 16 KB-os készülékes futás továbbra is külön ellenőrzést igényelnek, lásd #577 lent.)
- Repótakarítás: a hivatkozás nélküli régi dokumentumok az archívumba kerültek (PR #614, `a662b7d`); a Wear `localeConfig` bekerült a manifestbe (PR #615, `0e18068`) — a következő buildtől él.
- Nyitott fizikai készülékes próbák: kéttelefonos offline Drive-egyesítés; Wear OS kerek kijelző (szélek, görgetés); #600/#601 készülékes visszaigazolása (részletek az archívumban és a FIXES 209 gyűjtőben).

## Következő módosítások – fix/drive-release-scroll (alap 3be80643)
- #579. A programok, gyakorlatok és kedvencek azonosítónként egyesülnek. A driveCollectionRevisions1 a felhőben és a fiók cloudBase állapotában marad. Törlést csak teljes helyi listából következtetünk. A jelölések nem járnak le. 50 000 revízió felett a szinkron leáll. Régi, azonosító nélküli vagy duplikált soroknál a korábbi teljes listás szabály marad. Régi kliens nem őrzi meg garantáltan a jelöléseket. Élesítés előtt két telefonnal is ellenőrizendő az offline módosítás, törlés és visszatérés.
- #586. Az automatikus GitHub Release az igazoltan csak APK-t készítő futást kihagyja. A kézi kiadás teljes csomagot kér. Ellenőrzés: `node --test scripts/test_release_artifacts.mjs`.
- #590. A hagyományos témák görgethető paneljein és szűrősorain csak a további tartalom irányában halványul a szél. A fix gombok és a Liquid Glass rétegek kimaradnak.
- #577. `python3 scripts/verify_native_page_alignment.py phone.apk wear.apk`. Az 1.7.18-as #607 (07d2584d) APK-kban az arm64-v8a és x86_64 AndroidX graphics.path (mindkettő), illetve datastore_shared_counter (telefon) mind a hat példányának PT_LOAD igazítása 16384, a tömörítetlen ZIP-kezdetek ennek többszörösei. A readelf sem talált .symtab vagy .debug_info szakaszt. Az új kiadási csomagokat újra mérni kell. Az AAB-ból a Play által generált APK-k és a 16 KB-os készülékes futás külön ellenőrzést igényelnek.

## TrainPilot 1.7.18 – #607 és #608 (állapot tisztázandó)
- A két ág közös integrációja a felhasználó kérésére build nélkül történt. A #607 (07d2584d) 1888, a #608 (161bc3a1) 1895 sikeres teszttel rendelkezik külön-külön. A #607-es APK és AAB még nem tartalmazza a #608 változásait. A tervezett kódok: telefon 288400, óra 288402; a négynyelvű leírás: [1.7.18 jegyzet](docs/play-release-notes/1.7.18.md). Azóta az 1.8 (288500/288502) megjelent — hogy az 1.7.18-as terv él-e még, a tulajdonos dönti el. Részletek (közte a #608 felületi egységesítés és a #606 kültéri mérés leírása): [archívum](docs/archive/HANDOFF_2026-12-21_elozmeny.md).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- A Gyors edzés lapból nyitott részletnél a vissza most a nyitott lapot (`NavViewState.quickWorkoutTab`) állítja vissza; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött. Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## Korábbi kiadások
- 1.7.17 (288300/288302, PR #605 audit-kör), 1.7.16, 1.7.15 és a FIXES 201–209 részletei: [archívum](docs/archive/HANDOFF_2026-12-21_elozmeny.md) és a `docs/FIXES_*_gyujto.md` fájlok.
