# TrainPilot – aktuális átadás (2026-12-16)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd; az 1.7.12 részletei: [HANDOFF_2026-12-16_elozmeny.md](docs/archive/HANDOFF_2026-12-16_elozmeny.md), korábbiak: [HANDOFF_2026-12-15_elozmeny.md](docs/archive/HANDOFF_2026-12-15_elozmeny.md)).

## 1.7.14 · 288000 Play-jelölt (2026-12-16; #583, #585, #587, #588, #589; FIXES 196–200)
- Verzió (felhasználói döntés): `versionName` 1.7.14 marad, a belső kód emelkedik: telefon 288000, Wear OS 288002 (a kiadó szkript 100-zal osztható telefonkódot kér, ezért nem 287910); tag `v1.7.14-2880-<sha12>`. Az első 1.7.14 (287900/287902, `v1.7.14-2879-ec37f9bae750`) GitHub-kiadása az új után törlendő (felhasználói döntés); [Play-szöveg](docs/play-release-notes/1.7.14.md). A feltöltést a felhasználó végzi. A `1.7.13-test583` TESZT-kiadás nem Play.
- FIXES 196/197 ([gyűjtő](docs/FIXES_196_gyujto.md)): nyitott program háttérsávval, záró sáv a fejléc anyagából, 18 dp-s törlés/Mégse/Mentés pirula.
- FIXES 198 forrása: a felhasználó smaragd Liquid készülékképei (1.7.13-test583) + [audit](docs/DIZAJN_AUDIT_2026_12.md) (L1 helyesbítve: az elvetés-párbeszéd sötét, nem hiba). Mind a 12 pont mockupon jóváhagyva; részletek: [gyűjtő](docs/FIXES_198_gyujto.md).
- Javítva: Liquid fehér elsődleges gombok (12 hely → `TrainPilotGlassPrimaryButton`), kikapcsolt kapcsoló, sorozat-címke, „Folytatom”, Fejlődés „–”, emoji → vonalas ikon, „Galaxy Watch7”/„Kalória/pulzus”, dokk-vonal csak lapos témán, adatvédelmi szöveg halványítása, kártyás könyvtár, naptárcella.
- Nem változott: piros „Videó” gomb (felhasználói döntés); Programok fejléc/galéria halványítás (ütközne a #585 szabállyal); sugár-skála, további bedrótozott színek, 1,6× töréspontok (audit 1., 3., 4.).
- Szándékos teszt-frissítés: a 📅 a dátumszövegből ikonná vált (`HomePlannedTodayUntilMidnight…`, `Collector2779/2772…`). Őr: `Fixes198RegressionTest` – minden `primary` kitöltésű gomb üveg gomb.
- FIXES 199 (#588): Liquid könyvtár vissza a könnyű vonalas listára (a soronkénti üveg Liquidon akadozott – felhasználói tapasztalat), lapos témán a kártya 4 dp margóval. A #587 utáni main-aláírást (felhasználói döntés) leállítottam, abból nem lett release; az 1.7.14 a #588 merge-éből készül.
- FIXES 200 (#589): Programok lista és „Új program” egy panelen, közös háttérrel és kerettel, a lista alja elhalványul (készülékkép + jóváhagyott mockup alapján). Szándékos teszt-átírás: `Fixes194RegressionTest` (`bottomInPanel = true`, nincs `actionBarShape`); őr: `Fixes200RegressionTest`.
- FIXES 201 (`claude/egeszseg-szoveg-hc`, [gyűjtő](docs/FIXES_201_gyujto.md)): felhasználói visszajelzés – angol felületen magyar szinkronszövegek, nyers ISO olvasási idő, üres HC-csempéknél néma diagnózis. Javítva szövegszinten + `CORE_DATA_MISSING`; a felhasználó HC-forrása nem ellenőrzött.
- Nyitott: #586 (GitHub Release csak-APK futásra, merge-engedélyre vár). Készüléken NEM ellenőrzött.

## 1.7.13 (előző) · 287800 Play-jelölt (2026-12-16; #580, #581, #582; FIXES 193 pótlás, 194, 195)
- Verzió (felhasználói döntés): `versionName` 1.7.13, telefon 287800, Wear OS 287802; tag `v1.7.13-2878-<sha12>`; [Play-szöveg](docs/play-release-notes/1.7.13.md). A feltöltést a felhasználó végzi. A közbülső TESZT-kiadások (`1.7.12-test580/581`) nem Play.
- Tartalom ([gyűjtő](docs/FIXES_194_gyujto.md)): egyetlen közös oldalszélesség (`TrainPilotCardSpacing.ScreenGutter` 4 dp, #578), a Programok lista ablakát az „Új program” gomb zárja (a görgetési ablak az alsó sávnál ér véget), a törlés csempe nem kerek (a Material `IconButton` körre vágta; most `trainPilotClickable`), „Gyakorlat hozzáadása” dupla „+” megszűnt.
- Tanulságok: (1) main CI/aláírás alatt NE merge-elj docs-only commitot a mainre (az aláírás kihagyta a build jobokat; kézi `workflow_dispatch` kellett). (2) A wear `androidx.fragment:fragment:1.8.6` KELL (`lintVitalRelease`, #576). (3) A `PhoneScreenCatalogJvmTest` `exercise-detail-EN-1-false` egyszer ingadozott (`performMeasureAndLayout called during measure layout`), újrafutáskor zöld; ok nem bizonyított. (4) Nyers `.clickable` tilos (`PhonePressFeedbackUsageRegressionTest`): `trainPilotClickable`.
- Készüléken NEM ellenőrzött: a keret az alsó sávnál laposan vág-e minden Liquid témán; a közös szélesség minden oldalon (Liquid/lapos, nagy betű). Nyitott: [Drive-terv](docs/DRIVE_MERGE_TERV.md) (#579), [Play-javaslatok](docs/PLAY_JAVASLATOK_KOVETKEZO_BUILD.md) (#577), `claude/fixes-1-7-29` ág törlése (csak a felhasználótól).

## Korábbi kiadások (rövid)
- 1.7.11 / 287600 (#571, FIXES 191): a kijelölés a témák saját színében (chip, fülpár, kapcsoló, jelölőnégyzet); a `Fixes190RegressionTest` kitöltés-küszöbe szándékosan 2 → 1,5:1. Nyers `Checkbox` hívások (Beállítások, Google, edzés-sorok) és a Coach-csempék változatlanok.
- 1.7.10 / 287500 (#570, FIXES 190): közös jelölt festék (`MarkedSelection.kt`), keretes lapcímek, Felszerelésem ✓ jel; hátra: ✓ további chip-soroknál (készülék-teszt után).
- 1.7.9 / 287400 (#560…#568, FIXES 189): áttetsző alsó nav-sáv, kompakt előnézet, saját háttérkép gomb kivezetve (a mentett kép nem törlődik; a fotó-jelenet kód nem használt, külön takarítás). 1.7.8 és 1.7.7 részletei az archívumban.
- Készüléken NEM ellenőrzött (korábbiak): Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, 60 mp-es szünet lejárta, wakelock hatása; a hosszabb (több perces, szünetes) órás pulzus-próba; ha a jelzés sötétben újra „Óra vár”-ra vált, a teljes edzés alatti mód (akkuköltséggel) külön döntés.
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen); eldobható előnézeti ágak: `claude/fixes-190-preview*`, `claude/fixes-191-preview*` (törlés csak a felhasználótól).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- A Gyors edzés lapból nyitott részletnél a vissza most a nyitott lapot (`NavViewState.quickWorkoutTab`) állítja vissza; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött. Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).
