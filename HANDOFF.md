# TrainPilot – aktuális átadás (2026-12-15)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és átadók: `docs/archive/` (alapból ne olvasd; a 2026-12-14-es részletek: [HANDOFF_2026-12-15_elozmeny.md](docs/archive/HANDOFF_2026-12-15_elozmeny.md)).

## 1.7.11-test572 · TESZT-build, nem Play (2026-12-15; fixes-1-7-25, FIXES 192, #572)
- Verzió (felhasználói döntés: a build menjen ki, de ne a Play Console-ba): `versionName` 1.7.11-test572 (a korábbi `-testNNN` minta), belső kód változatlan: telefon 287600, Wear OS 287602; kiadás-tag `v1.7.11-test572-2876-<sha12>`, „· TESZT” címmel, nem „latest”. A tervezett 1.7.12 (287700 / 287702, [Play-szöveg](docs/play-release-notes/1.7.12.md) kész) NEM készült el: verzióemelés, Play-feltöltés és az átnéző ügynök javításai hátra. Az 1.7.11 / 287600 a kiadásban van (`v1.7.11-2876-a44f6f5c044f`).
- FIXES 192 ([gyűjtő](docs/FIXES_192_gyujto.md)): (A) Kezdőlap: a lenyitott aktív-program kártya élő üveg-lencséje akadt (a beágyazott szerkesztővel ~1500 dp magas); lenyitva korlátos festék (`liquidDropMaterial(…, Panel, live = false)`) és egyetlen `TrainPilotAnimatedDisclosure`; a Programok lap már korábban rendben volt. (B) Szerkesztő és programlista Liquidben: számkorong, összefoglaló címkék, mezőcsempék, nagy léptető-doboz (az ovális −/+ marad), zöld Mentés / Mégse, törlés-csempe, aktív-jelvény és nyíl (`ProgramEditorControls.kt`). Az A/B nap fülpár szándékosan változatlan. Jóváhagyott mockup.
- Natív hibakeresési szimbólumok: `ndk { debugSymbolLevel = "SYMBOL_TABLE" }` (telefon és Wear release). Az AGP kihagyja a már lecsupaszított AndroidX `.so` fájlokat, ezért a Play-figyelmeztetés megmaradhat; ellenőrzés a kész AAB-n: `BUNDLE-METADATA/com.android.tools.build.debugsymbols/`.
- 16 kB-os lapméret: az aktuális AndroidX-verziók `.so` fájljai (graphics-path 1.1.0, datastore 1.1.7, camera-core 1.5.0) 16384 bájtra igazítottak, függőséget nem módosítottunk; a végső bizonyíték a Play-ellenőrzés az új AAB-n.
- Átnéző ügynök (csak olvasó, Sonnet, max): 20 találat; a javítása félbeszakadt, a félkész munka NEM commitolt (`.claude/worktrees/fixes-1-7-26`). Fő pontok: GPS-kapcsoló KI + Kültéri Start → `startForeground` nélküli `stopSelf` (összeomlás), testsúly-dialógus hibás szövegnél a korábbi súlyt menti, a lista a tartós írás előtt frissül, éjfél után befagyott „ma”; a többi kisebb. Védett (óra-szinkron, Drive-összefésülés, deeplink, Room-séma) tulajdonosi döntés.
- Készüléken NEM ellenőrzött: a Kezdőlap-lenyitás simasága (a lag okát kódból igazoltuk, nem mértük), a szerkesztő megjelenése minden Liquid témán.

## Korábbi kiadások (rövid)
- 1.7.11 / 287600 (#571, FIXES 191): a kijelölés a témák saját színében (chip, fülpár, kapcsoló, jelölőnégyzet); a `Fixes190RegressionTest` kitöltés-küszöbe szándékosan 2 → 1,5:1. Nyers `Checkbox` hívások (Beállítások, Google, edzés-sorok) és a Coach-csempék változatlanok.
- 1.7.10 / 287500 (#570, FIXES 190): közös jelölt festék (`MarkedSelection.kt`), keretes lapcímek, Felszerelésem ✓ jel; hátra: ✓ további chip-soroknál (készülék-teszt után).
- 1.7.9 / 287400 (#560…#568, FIXES 189): áttetsző alsó nav-sáv, kompakt előnézet, saját háttérkép gomb kivezetve (a mentett kép nem törlődik; a fotó-jelenet kód nem használt, külön takarítás). 1.7.8 és 1.7.7 részletei az archívumban.
- Készüléken NEM ellenőrzött (korábbiak): Liquid megjelenés, sűrű napló-sorok és összecsukott visszajelzés, 3 mp-es automatikus tovább, 60 mp-es szünet lejárta, wakelock hatása; a hosszabb (több perces, szünetes) órás pulzus-próba; ha a jelzés sötétben újra „Óra vár”-ra vált, a teljes edzés alatti mód (akkuköltséggel) külön döntés.
- Nyitott: a régi `v1.7.7-2850-6d00c10f71ff` nem előzetes kiadás hibásan jelölt (törlés csak a felhasználótól, GitHub felületen); eldobható előnézeti ágak: `claude/fixes-190-preview*`, `claude/fixes-191-preview*` (törlés csak a felhasználótól).

## Gyakorlatrészlet bezárása → eredeti hely (claude/clever-carson-0gkbid, bb91bbd8 alapon)
- A Gyors edzés lapból nyitott részletnél a vissza most a nyitott lapot (`NavViewState.quickWorkoutTab`) állítja vissza; teszt: `ExerciseDetailReturnRegressionTest` (4 eset). Helyben nincs fordítás, CI kell; készüléken nem ellenőrzött. Hátra: más, nem útvonal-alapú lapok (ha van még Kezdőlapra visszatérő hely, jelezd, melyik).
