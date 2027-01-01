# TrainPilot – aktuális átadás (2026-12-30)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd; a 2026-12-21 előtti teljes HANDOFF: [HANDOFF_2026-12-21_elozmeny.md](docs/archive/HANDOFF_2026-12-21_elozmeny.md), az 1.7.13 részletei: [HANDOFF_2026-12-17_elozmeny.md](docs/archive/HANDOFF_2026-12-17_elozmeny.md), az 1.7.12 részletei: [HANDOFF_2026-12-16_elozmeny.md](docs/archive/HANDOFF_2026-12-16_elozmeny.md), korábbiak: [HANDOFF_2026-12-15_elozmeny.md](docs/archive/HANDOFF_2026-12-15_elozmeny.md)).

## TrainPilot 1.9.0 – telefon 290600, Wear OS 290602
- A #633 javítja az álló edzés felső sávját. A telefon és az óra egymás mellett marad. Csak telefonnal a vezérlésjelzés az időzítő mellé kerül, ha elfér.
- A rögzített edzéssávok (telefon–óra váltó és idő, alsó műveletsáv) majdnem fedő, enyhén torzító Liquid üveget kaptak (`stickyBarGlass`, `GlassContentBackdrop.kt`). Fekvő módban a tartalom a közös alsó sáv alá is befut. Android 13 alatt, energiatakarékosban és lapos témán a korábbi fedő festék marad. A többi rögzített fejlécnek már volt felülete.
- [Play-változásnapló](docs/play-release-notes/1.9.0.md). Készülékpróba hátravan: álló és fekvő olvashatóság és görgetés futó időzítő mellett.

## TrainPilot 1.8.9 – telefon 290400, Wear OS 290402
- A #631 utolsó készülékpróbája a fekvő elrendezéssel, az új Liquid hátterekkel és a kültéri edzés felületével. [Tesztelőzmények](docs/LANDSCAPE_1.9.md) · [Play-változásnapló](docs/play-release-notes/1.8.9.md).

## TrainPilot 1.8.4 – lezárva, telefon 289100, Wear OS 289102
- Az első indítás Profil lépésében a Magasság és Testsúly felett nyílik a Mértékegységek sor. A választás azonnal mentődik, a profil kihagyásakor is megmarad. A terv cm és kg értékeket kap. A közös beállítást a telefon az órára is továbbítja.
- Ellenőrzéshez a FirstRunPlannerRegressionTest mellett próbáld ki az egységváltást nagy betűmérettel és az óraszinkront.

## TrainPilot 1.8.4 – telefon 289000, Wear OS 289002
- A Kezdőlapon és a Beállításokban egymástól függetlenül választható kg vagy lb, cm vagy ft + in, illetve km vagy mi. Az óra szinkron után átveszi a választást. A tárolt adatok és a telefon–óra edzésparancsok metrikus egységeket használnak. A GPS részidői a mért kilométerekhez tartoznak.
- A #627 a #605 visszajelzései alapján egységesíti a napló, a térkép, a fejlődés és az egészségadatok dátumait, és a mentett, személyre szabott program adatait a kiválasztott nyelven jeleníti meg. Az edzés közbeni fájdalomjelzést korábban a #621 javította. A Crusoe-jelzések a külön alkalmazáshoz tartoznak.
- [Play-szövegek](docs/play-release-notes/1.8.4.md). Készülékpróba: lb-ben rögzített edzéssúly, ft + in magasság és mi-ben bevitt kültéri táv, valamint az óraszinkron.

## TrainPilot 1.8.3 – telefon 288800, Wear OS 288802
- Az egészségnapló export- és visszaállítási korlátja egységes, a sikertelen visszaállítás megőrzi a szinkronra váró napokat: [FIXES_1.8.3](docs/FIXES_1.8.3.md). [Play-szövegek](docs/play-release-notes/1.8.3.md) (az 1.8 óta minden újdonság, mert a Play-en az az utolsó rögzített kiadás). A FIXES-ben a Coach-teszt időtúllépésének valószínű oka és a tesztizoláció.
- A javítások kódja a `3b2106a` commiton zöld (`51924457067`, 1934/0/0/0, R8 és DEX is).
- Kiadva: [`v1.8.3-2888-f135541ea423`](https://github.com/fuloplevente1998/Native-AI-Studio/releases/tag/v1.8.3-2888-f135541ea423) (PR #625, main `f135541`, CI `51928168153`, 1934/0/0/0; aláírás `51928823575`). A négy fájl hash-e, verziója, aláírója (azonos az 1.8.2-vel) és a 16 KB-os igazítás ellenőrizve. A weboldal 1.8.3-at mutat. Play- és Drive-feltöltés nem történt.
- Hátra: a FIXES tábla készülékes próbája (megszakított visszaállítás, majd szinkron).

## TrainPilot 1.8.4 – telefon 288900, Wear OS 288902
- 530 függő nap fölött a Health Connect szinkron kötegekben halad, nem áll le: [FIXES_1.8.4](docs/FIXES_1.8.4.md). [Play-szövegek](docs/play-release-notes/1.8.4.md) (az 1.8 óta minden újdonság). A megoldás a `NativeHealthSync.run` `readWithinLimit` és `settled` része.
- A javítás kódja a `2deafe4` commiton zöld (`51931183426`, 1941/0/0/0, R8 és DEX is).
- Kiadás: a main merge utáni zöld CI → persistent signing → [GitHub Releases](https://github.com/fuloplevente1998/Native-AI-Studio/releases) (`v1.8.4-2889-…`), utána a weboldal verziósora. Play- és Drive-feltöltés nem része.
- Hátra: a FIXES 1.8.2–1.8.4 táblák készülékes próbái ezen a verzión. A kimaradt fordítások, az lb/mi kijelzés és a mértékegységek mentése javítva: [FIXES_1.8.4](docs/FIXES_1.8.4.md) alsó táblája.

## TrainPilot 1.8.2 – telefon 288700, Wear OS 288702
- Az 1.8.1 utáni átnézés kilenc javítása: [FIXES_1.8.2](docs/FIXES_1.8.2.md). [Play-szövegek](docs/play-release-notes/1.8.2.md) (az 1.8.1 újdonságaival együtt, mert a Play-en az utolsó rögzített kiadás az 1.8).
- Kiadva: [`v1.8.2-2887-cf95fda28dc4`](https://github.com/fuloplevente1998/Native-AI-Studio/releases) (main `cf95fda`, CI `51631759676`, 1930/0/0/0). Play- és Drive-feltöltés nem történt.
- A javítások kódja zöld volt a `7f17db5` commiton (`51626043288`, 1930/0/0/0). Az első körben (`51624741408`) a `WorkoutCoachAdviceRegressionTest` figyelő tesztje egyszer időtúllépett (`error=true`), lásd fent.
- A weboldal (`TrainPilot.io`) 1.8.2-re frissült. Hátra: a FIXES tábla készülékes próbái.

## TrainPilot 1.8.1 – telefon 288600, Wear OS 288602
- A #615 rendszerbeli órás nyelvválasztása, a #621 [fájdalomjelzése](docs/FIXES_1.8.md) és a #618–620, #622 belső változásai együtt. [Play-szövegek](docs/play-release-notes/1.8.1.md).
- Készüléken ellenőrizendő az órás alkalmazásnyelv és a fájdalomjelzés mindkét választása telefonos vezérlésnél.
- A Play Console éles hozzáférési kérelme legkorábban 2026. december 30-án, az aktuális jogosultság ellenőrzése és külön jóváhagyás után.

## TrainPilot 1.8 – telefon 288500, Wear OS 288502 (aktív)
- A #610, #611, #612 és #613 a main ágba került (`59120905`). A [Play-szövegek](docs/play-release-notes/1.8.md) elkészültek, a CI mind a 8 feladata zöld (`50852803628`), és az aláírt csomagpár megjelent a `v1.8-2885-591209055c83` GitHub Release-ben (mindkét APK + AAB).
- A kiadás a Play Console zárt teszt sávjain (telefon Alpha, Wear OS Beta) 2026-12-21 19:15 óta **aktív**, 173 országban.
- A `288500/288502` APK-k 16 KB oldaligazítása újramérve (`scripts/verify_native_page_alignment.py`): minden 64 bites .so PT_LOAD igazítása 16384, a tömörítetlen ZIP-kezdetek rendben — **megfelel**. (Az AAB-ból a Play által generált APK-k és a 16 KB-os készülékes futás továbbra is külön ellenőrzést igényelnek, lásd #577 lent.)
- Új kiadási csomagoknál a 16 KB-mérést meg kell ismételni (#577).
- Repótakarítás: a hivatkozás nélküli régi dokumentumok az archívumba kerültek (PR #614, `a662b7d`); a Wear `localeConfig` bekerült a manifestbe (PR #615, `0e18068`) — a következő buildtől él.
- Nyitott fizikai készülékes próbák: kéttelefonos offline Drive-egyesítés; Wear OS kerek kijelző (szélek, görgetés); #600/#601 készülékes visszaigazolása (részletek az archívumban és a FIXES 209 gyűjtőben).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- A Gyors edzés lapból nyitott részletnél a vissza most a nyitott lapot (`NavViewState.quickWorkoutTab`) állítja vissza; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött. Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).

## Korábbi kiadások
- Az 1.7.18-as terv (#607/#608) elvetve — az 1.8 a frissebb kiadás (tulajdonosi döntés, 2026-12-21).
- A `fix/drive-release-scroll` kör (#579/#586/#590/#577) a PR #609-cel mergelve, az issue-k lezárva; a szabályok részletei: [archívum](docs/archive/HANDOFF_2026-12-21_elozmeny.md).
- 1.7.17 (288300/288302, PR #605 audit-kör), 1.7.16, 1.7.15 és a FIXES 201–209 részletei: [archívum](docs/archive/HANDOFF_2026-12-21_elozmeny.md) és a `docs/FIXES_*_gyujto.md` fájlok.
