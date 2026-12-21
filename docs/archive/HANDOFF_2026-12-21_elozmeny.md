# TrainPilot – átadás-előzmény (2026-12-21 előtti állapot)

> Ez a fájl a HANDOFF.md 2026-12-21-i karcsúsításakor került az archívumba: a korábbi
> HANDOFF.md teljes szövege változtatás nélkül. Az aktuális állapot a gyökér HANDOFF.md-ben van.

# TrainPilot – aktuális átadás (2026-12-21)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd; az 1.7.13 részletei: [HANDOFF_2026-12-17_elozmeny.md](docs/archive/HANDOFF_2026-12-17_elozmeny.md), az 1.7.12 részletei: [HANDOFF_2026-12-16_elozmeny.md](docs/archive/HANDOFF_2026-12-16_elozmeny.md), korábbiak: [HANDOFF_2026-12-15_elozmeny.md](docs/archive/HANDOFF_2026-12-15_elozmeny.md)).

## TrainPilot 1.8 – telefon 288500, Wear OS 288502
- A #610, #611, #612 és #613 a main ágba került (`59120905`). A [Play-szövegek](docs/play-release-notes/1.8.md) elkészültek, a CI mind a 8 feladata zöld (`50852803628`), és az aláírt csomagpár megjelent a `v1.8-2885-591209055c83` GitHub Release-ben (mindkét APK + AAB).
- A Play Console-feltöltést a tulajdonos végzi. Újramérendő a `288500/288502` csomagok 16 KB oldaligazítása, valamint a nyitott fizikai készülékes próbák (kéttelefonos Drive-egyesítés, Wear OS kerek kijelző, #600/#601).
- A hivatkozás nélküli régi `docs/FIXES_*.md` fájlok (36 db) és az `AISTUDIO_REFINEMENT_REPORT.md` a `docs/archive/` alá kerültek (`chore/repo-cleanup-2026-12-21`).

## Következő módosítások – fix/drive-release-scroll (alap 3be80643)
- #579. A programok, gyakorlatok és kedvencek azonosítónként egyesülnek. A driveCollectionRevisions1 a felhőben és a fiók cloudBase állapotában marad. Törlést csak teljes helyi listából következtetünk. A jelölések nem járnak le. 50 000 revízió felett a szinkron leáll. Régi, azonosító nélküli vagy duplikált soroknál a korábbi teljes listás szabály marad. Régi kliens nem őrzi meg garantáltan a jelöléseket. Élesítés előtt két telefonnal is ellenőrizendő az offline módosítás, törlés és visszatérés.
- #586. Az automatikus GitHub Release az igazoltan csak APK-t készítő futást kihagyja. A kézi kiadás teljes csomagot kér. Ellenőrzés: `node --test scripts/test_release_artifacts.mjs`.
- #590. A hagyományos témák görgethető paneljein és szűrősorain csak a további tartalom irányában halványul a szél. A fix gombok és a Liquid Glass rétegek kimaradnak.
- #577. `python3 scripts/verify_native_page_alignment.py phone.apk wear.apk`. Az 1.7.18-as #607 (07d2584d) APK-kban az arm64-v8a és x86_64 AndroidX graphics.path (mindkettő), illetve datastore_shared_counter (telefon) mind a hat példányának PT_LOAD igazítása 16384, a tömörítetlen ZIP-kezdetek ennek többszörösei. A readelf sem talált .symtab vagy .debug_info szakaszt. Az új kiadási csomagokat újra mérni kell. Az AAB-ból a Play által generált APK-k és a 16 KB-os készülékes futás külön ellenőrzést igényelnek.

## TrainPilot 1.7.18 – #607 és #608
- A két ág közös integrációja a felhasználó kérésére build nélkül történt. A #607 (07d2584d) 1888, a #608 (161bc3a1) 1895 sikeres teszttel rendelkezik külön-külön. A #607-es APK és AAB még nem tartalmazza a #608 változásait. Kiadás előtt a közös main teljes ellenőrzése és új aláírt csomag szükséges.
- A #606 a main ágba került (40c0d240). A 50761899827 futásban 1888 teszt sikeres, a 50762950961 aláírás és a 50764380282 GitHub Release még 1.7.17-es kódokkal készült.
- A telefon 288400, az óra 288402. A két négynyelvű leírás a [kiadási jegyzetben](docs/play-release-notes/1.7.18.md) található. A készülékes elfogadás és a Play Console feltöltése külön ellenőrzendő.

## Felületi egységesítés – #608 (161bc3a1)
- Közös kártyamargók, tördelhető műveletek, mért szélesség alapján elrendezett heti célok, edzésösszesítő és gyakorlatadatok. AdaptiveSurfaceRegressionTest és a telefonos 160%-os előnézetek.
- Wear OS-en mindhárom gyorsedzés elérése kis kijelzőn, rövid átadásfelirat, közös mérési kártyák. Ellenőrizendő a kerek kijelző széle és a görgetés valódi órán.

## Kültéri mérés – #606 (40c0d240)
- #606 – A friss telefonos GPS-sebesség mellett a pillanatnyi tempó látszik. Az órás zónák csak élő pulzussal és saját megadott maximummal működnek. Közös kártyabelsők és azonos mezőháttér/körvonal. Vizuális ellenőrzéshez a Petrol és Menta témájú demó a PhoneVisualPreviewJvmTest-ben van.
- #606 – Az egymás alatti sorozatmezők a közös 12 dp oldalsó térközt kapják. Izomterhelésnél a százalékos oszlop nagy betűkkel is egy sorban marad. Ellenőrzés 360 dp szélességgel és 160%-os betűmérettel a StudioStrengthSetCardRegressionTest és a StudioProgressUiRegressionTest osztályban.
- #606 – Nagy betűnél külön sorba kerülnek a könyvtár nézetgombjai, szélesebbek a cserelehetőségek. Az edzésgombsor a lokalizált feliratok mért szélességéhez igazodik. Készülékpróba 160%-on a szűrőkkel, illetve a Következő → Mentés váltással.
- A visszaigazolt órás gyorsedzés GPS-adatai után külön gomb indít telefonos szakaszt. Telefonon és órán külön kapcsolható a GPS-idő automatikus szünete. A napló útvonaltérképén a teljes kilométerek részideje a megőrzött GPS-szakaszokból újraszámolható. A kézi edzésszünet ettől független.
- Készülékpróba: séta → átvétel → GPS folytatása → megállás → újraindulás → kilométerhatár → mentés, mindkét útvonal és az összesített táv ellenőrzése.

## Audit – Drive, Wear, Room és kódtakarítás (fix/audit-drive-wear-durability, alap a45cae99)
- **6. kör** – A napló összes hónapjánál elmarad a dátumfeloldás, intervallumnál csak a megfelelő sorokban keresünk szöveget. JournalEntryFilterTest (1000 sor). A három mérőképernyő közös sorozatszámlálót használ (WorkoutSetProgressTest). A 50466864247 futás 1.json fájlja az app/schemas alatt, a CI az identityHash-t is figyeli. Testsúlynál az összesítő csak üres listára fut (LatestMeasuredKgTest). Az egészségnapló csak a következő hetet fogadja el egyszer (50473234133, duplikált napkulcs). Készüléken újratesztelendő a Kültéri → Séta → GPS → telefonos átvétel → mentés, majd a térkép és a helyreállítás. Az órás útvonal csak azonosított GPS-szakaszok idejével igazolhat üres sorozatot.
- Hiányos Drive-lista és kért mentés hibájánál leállás, törlés előtt a megmaradó és a régi példányok ellenőrzése. Többletletöltés lehet, ha háromnál több mentés van.
- Wear parancssor és nyugták ellenőrzése, hibás írás visszaállítása, megtelt sornál az eredeti DataItem megmarad. A sérült tartalom helyreállítása külön feladat.
- C tesztlista PR-szűrője javítva. 20 helyi Python-ellenőrzés zöld. A 2. kör a Drive-időpontokat és a megőrzést egységesen rendezi, a 48 archív helyet az eszközönkénti legrégebbiek után időrendben tölti fel a legújabbaktól kezdve. A mérési sáv a kijelzéskor is ellenőrzi a minta korát és a pulzust. Hiányzó kalóriaadatnál csak pulzus látszik. 4. kör – Wear GPS-minták mentése és állapotellenőrzés közös háttérszálon. Lezáráskor az éppen futó írásra várunk. Tesztelendő a késői pont, újraindítás, engedély-visszavonás és telefonra átadás.
- 3. kör – Room v1 sémaexport, összevetés a kiadott APK SQL-jével, újranyitási teszt és Drive-hibafordítás. A séma és az app verziója változatlan. Következő a PR CI, a generált 1.json ellenőrzése és megőrzése, majd készülékes újraküldés, lezárt kijelzős mérés és tesztfiókos helyreállítás.
- 5. kör – 27 régi fájl, 22 használaton kívüli Gradle-alias és 16 verziókulcs eltávolítva. A NativeMainMenu és a friendlyHealthSourceName megmaradt. Az átfedő f37d8ce3 ágat ne olvaszd rá. A #605 első futása (50466864247) mind a 8 feladatban zöld, a Room v1 SQL egyezik. [1.7.14 korábbi átadás](docs/archive/HANDOFF_2026-12-19_1.7.14.md)

## FIXES 209 – óra mérés elakadása (#600) + overlay nyelvváltás villogása (#601) (ág `fix/wear-sync-601-nyelv`, draft PR; nincs verzióemelés)
- [Gyűjtő](docs/FIXES_209_gyujto.md). #600: `LIVE_DATA_MS` 30→75 mp; kérésfrissesség 15→60 mp; korlátozott edzés közbeni újra-kérés (max. 3, 0/60/120 mp backoff, csak elavult nyugta esetén); élő-adat sáv az állapotfejben a jóváhagyott mockup szerint (● Óra mér · ♥ pulzus · 🔥 kalória, a nyugta summary mezőiből, csak ez a sor módosul).
- #601: a `key(I18nOverlay.code)` teljes újraépítés kivezetve; atomikus overlay-váltás (tábla-előtöltés → állapotváltás); `I18nOverlay.deactivate()` + generációs őr; `MuscleHeatmapCard` remembered szövegei overlay-kódra kulcsolva. Crossfade szándékosan nincs (indoklás a gyűjtőben).
- Tesztek: 510/351 frissességi és újra-kérési esetek, wear 351 szándékos frissítés, 205 `deactivate`, új `Fixes209LanguageSwitchStateTest` (állapot-túlélés + forrásőr). Készüléken NEM ellenőrzött: #600-nál a HS-minta / szolgáltatás-pusztulás / Data Layer kérdés csak TrainPilot510 logcattel dönthető el; #601-nél a váltási élmény (Android 13+ recreate mellett) készüléken mérendő.

## 1.7.16 · 288200 Play-jelölt (2026-12-17; #599; FIXES 208)
- Verzió (felhasználói döntés): `versionName` 1.7.16, telefon 288200, Wear OS 288202; tag `v1.7.16-2882-<sha12>`; [Play-szöveg](docs/play-release-notes/1.7.16.md) (1.7.14 óta minden újdonság). A feltöltést a felhasználó végzi; az 1.7.15 nem került Playre.
- [FIXES 208](docs/FIXES_208_gyujto.md): az óra app nem nyílt meg indításkor (gyors/tervezett/másik napi). Megnyitás 4× újrapróbálva (~3 mp), saját lap fókusza nem akadály (RESUMED). CI `6cab815f`: 1812 teszt, 0 hiba. Készüléken nem ellenőrzött; ha továbbra sem nyílik: óra alvó kijelző + napló.
## FIXES 205 – Wear (óra) fordítás 16 overlay nyelvre (ág `fix/wear-i18n-205`, draft PR; nincs verzióemelés, nincs merge)
- Új `WearOverlay` a wear modulban: az óra a saját rendszernyelvét követi; a 16 overlay nyelven a `wear/src/main/assets/i18n/wear_<kód>.json` táblából fordít (kulcs = magyar szöveg), egyébként a hu/en/de/ro viselkedés változatlan. Katalógus: `wear/src/i18n/source_wear.json`, 448 szöveg; `tools/i18n/extract_wear.py` audit 0; `tools/i18n/check_wear.py` mind a 16 nyelvre 448/448 OK. Teszt: `WearI18nOverlay205Test`. Részletek: [gyűjtő](docs/FIXES_205_gyujto.md) Wear-szakasza.
- Tárolt/egyeztetett szövegek (health hibaüzenetek, `WEAR_LOCATION_*`, „/láb”, „/kar”) nem fordítódnak, csak a megjelenítésük. Készüléken nem ellenőrzött; CI a draft PR-on.
## FIXES 205 – további nyelvek + nyelvválasztó A (1. kör mergelve: #595 `daa74edf` a 206+207-tel; 2. kör: ág `claude/nyelvek-20b`, draft PR; nincs verzióemelés)
- [Gyűjtő](docs/FIXES_205_gyujto.md). 4 beépített nyelv + overlay-táblák (`assets/i18n`): es, fr, it, pt, pl, nl, cs, sk (#595); a 2. körben hr, sv, tr, uk, ja, ko, zh, id (mind a 20 nyelv). Választó: „Az app nyelve” sor → kereshető lista. Tárolás `languageOverlay205`, mentésben `languageCode205`.
- 2. kör: élő sáv „Fut” angolul „In progress” (a „Running” tevékenységnév maradt, külön kulcs), +3 kulcs (App language, Search language, In progress), Cycle-javítás cs/nl. Hátra: óra-fordítás ([átadó](docs/FIXES_205_maradek_nyelvek.md)). Készüléken nem ellenőrzött.

## FIXES 206 + 207 – óra app megnyitása edzésindításkor; élő adat kikapcsolt órakijelzőnél (ág `claude/ora-megnyitas`, draft #594; nincs verzióemelés)
- [207 gyűjtő](docs/FIXES_207_gyujto.md): felhasználói jelzés – sötét órakijelzőnél a telefon „adatra vár”, kijelző felébredésekor mér. Az 5 mp-es pulzus-kötegelés most a teljes mérés alatt él (minden indításnál, ha az óra kínálja); a FIXES 185/A egyszeri ablaka és visszakapcsolása megszűnt. Készüléken nem ellenőrzött, akkumulátorhatás mérendő.
- [Gyűjtő](docs/FIXES_206_gyujto.md). Első indításkor a telefon azonnal megnyitja a TrainPilotot az órán (ellenőrzött `startWatchMeasurementRemotely`), siker csak futó mérés visszaigazolással; folytatáskor és sikertelen megnyitáskor a régi háttérkérés. Szinkronszabályok és óra kód változatlan. Készüléken nem ellenőrzött.

## FIXES 204 – rendszer szintű nyelvválasztó (mergelve: #593, `495080f6`; nincs verzióemelés)
- [Gyűjtő](docs/FIXES_204_gyujto.md). Android 13+ menü (Beállítások › Alkalmazások › TrainPilot › Nyelv): 4 nyelv + „Rendszer alapértelmezése” (= „Telefon nyelve”). `SystemAppLocaleSync` kétirányú: amelyik oldalt utoljára állították, az érvényes; frissítéskor az app nyelve marad. Az app felülete nem változott.
- `bundle { language { enableSplit = false } }` (minden nyelv erőforrása települ). Készüléken nem ellenőrzött (menü, újraépülés nyelvváltáskor).

## FIXES 202 – telefon nyelve + beégetett magyar szövegek (mergelve: #592, `b040e510`; nincs verzióemelés)
- CI zöld `4391bfe5` fejen: nyers XML 321 fájl, 1801 teszt, 0 hiba (Fixes202 8/8, őr 2/2). Az 1. kör 213 bukása a `TrainPilotUiState` JVM 255-slot korlátja volt → `languageAutoState` a ViewModelben; a UiState-be új mező csak meglévő kiváltásával kerülhet.
- [Gyűjtő](docs/FIXES_202_gyujto.md). Jóváhagyott mockup A: „Telefon nyelve” kapcsoló a 4 nyelv fölött (Beállítások + bevezető). Friss telepítés a telefon nyelvén (más nyelv → angol), meglévő felhasználó nyelve marad, kézi választás kikapcsolja az automatát; mentésben `languageAuto202`.
- +164 mondat/+10 előtag a `NativeStatusText` táblában (`NativeStatusRows202.kt`), új fordító-kimenetek (Google-szinkron, óraadat-kártya, egészség-szinkron sor). Motor-, szinkron-, ownership/ACK-logika nem változott.
- Őr: `Fixes202HungarianLiteralGuardTest` + `fixes202_hungarian_baseline.tsv` (312, csak csökkenhet). Hátra: óra mérési állapotok, `HealthReadingsProjection`, videó-hibák. Nincs Android 13 `localeConfig`. Készüléken nem ellenőrzött.
- Következő: FIXES 204 CI → FIXES 203 – #590 szél-fade az 1–4. helyen (űrlaplapok, könyvtár, Coach lista, chipsorok), előtte/utána valós képpel.

## 1.7.15 · 288100 Play-jelölt (2026-12-17; #591; FIXES 201)
- Verzió (felhasználói döntés, Playre nem került): `versionName` 1.7.15, telefon 288100, Wear OS 288102; tag `v1.7.15-2881-<sha12>`; [Play-szöveg](docs/play-release-notes/1.7.15.md). A feltöltést a felhasználó végzi.
- FIXES 201 ([gyűjtő](docs/FIXES_201_gyujto.md)), felhasználói visszajelzés: angol felületen magyar szinkronszövegek → `HealthSyncText` 4 nyelven (magyar szó szerint a régi); „Utolsó adatolvasás” helyi idő; új `CORE_DATA_MISSING` diagnózis, ha a Health Connect napja nem hoz lépést/pulzust/alvást/aktív kalóriát/edzést. Szinkron-, engedély- és adatlogika nem változott.
- GitHub-kiadás `v1.7.15-2881-15af9319cb22` ellenőrizve (APK: 288100/288102, 1.7.15, `com.TrainPilot.com`, aláíró `cd2da9ea…193c`).
- Készüléken NEM ellenőrzött; a visszajelző telefonján a HC-forrás (pl. Samsung Health → Health Connect megosztás) nem bizonyított. Ha a „Syncing…” percekig marad, az külön hiba.
- Nyitott: #586 (GitHub Release csak-APK futásra), #590 (szél-fade dizájnelem dokumentáció, jelöltválasztásra vár), a régi `v1.7.14-2879-ec37f9bae750` GitHub-kiadás és címke törlése (a munkamenetnek tiltott, a felhasználó a GitHub felületén törli).

## Korábbi kiadások (rövid)
- 1.7.13 / 287800 (#580–#582, FIXES 193 pótlás, 194, 195): közös 4 dp oldalszélesség, Programok lista ablakát az „Új program” zárja, nem kerek törlés csempe; részletek és tanulságok az archívumban.
- 1.7.11 / 287600 (#571, FIXES 191): a kijelölés a témák saját színében (chip, fülpár, kapcsoló, jelölőnégyzet); a `Fixes190RegressionTest` kitöltés-küszöbe szándékosan 2 → 1,5:1. Nyers `Checkbox` hívások (Beállítások, Google, edzés-sorok) és a Coach-csempék változatlanok.
- 1.7.10 / 287500 (#570, FIXES 190): közös jelölt festék (`MarkedSelection.kt`), keretes lapcímek, Felszerelésem ✓ jel; hátra: ✓ további chip-soroknál (készülék-teszt után).
- 1.7.9 / 287400 (#560…#568, FIXES 189): áttetsző alsó nav-sáv, kompakt előnézet, saját háttérkép gomb kivezetve (a mentett kép nem törlődik; a fotó-jelenet kód nem használt, külön takarítás). 1.7.8 és 1.7.7 részletei az archívumban.
- Készüléken NEM ellenőrzött (korábbiak): Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, 60 mp-es szünet lejárta, wakelock hatása; a hosszabb (több perces, szünetes) órás pulzus-próba; ha a jelzés sötétben újra „Óra vár”-ra vált, a teljes edzés alatti mód (akkuköltséggel) külön döntés.
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen); eldobható előnézeti ágak: `claude/fixes-190-preview*`, `claude/fixes-191-preview*` (törlés csak a felhasználótól).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- A Gyors edzés lapból nyitott részletnél a vissza most a nyitott lapot (`NavViewState.quickWorkoutTab`) állítja vissza; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött. Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).
