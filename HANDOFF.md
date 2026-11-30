# TrainPilot – aktuális átadás (2026-11-30)

**Indulás: [AGENTS.md](AGENTS.md)**. Innen minden modell a saját profilját és a közös munkarendet éri el.
Kódmunka: [CODEMAP](docs/CODEMAP.md) releváns része → célzott forrás/teszt. Ez a lap állapot, nem engedély.
Régi teljes átadó: [archív pillanatkép](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md).

## Aktív draft PR #473 – widget + #474 kültéri Liquid térkép

- Ág `feat/workout-home-widget`; ellenőrzött dokumentáció előtti kód-head `6043f0ae72783a9d66c0eaa6dc00f48ab5994e82`;
  PR alap `8617aadd9ceef74aaae0035e91549957b8e6b177`. Az aktuális HEAD/CI-t GitHubon ellenőrizd.
- Widget: launcher méret, mentett paletta, edzés/pihenő a meglévő natív állapotból,
  Chronometer, edzés nélkül Edzés fül; natív állapot- és RemoteViews-regresszió.
- #474: opak palettafüggő alap a térkép fejléc/mérőszám/vezérlő és GPS-hiba körül;
  közös Liquid térképstílus-választó, körvonalas GPS indítógomb; célzott regresszió.
- #473-ban dokumentációs rendezés is készül: egy belépés, közös workflow, külön profilok,
  rövid HANDOFF és célzott CODEMAP; alkalmazáskódhoz ez a dokumentációs változás nem nyúl.
- Ellenőrzés: a végső PR HEAD-re vonatkozó közös CI/nyers XML ellenőrzendő; fizikai Samsung launcher
  méretezés, témafrissítés, háttérből megnyitás, pihenő/szünet és valódi Maps sötét/világos stílus,
  aktív/kész állapot, érintések függők. Zöld CI nem fizikai elfogadás.
- Következő: a végleges PR SHA és CI ellenőrzése, célzott review, készülékes elfogadás.
  Main merge/release nincs ezzel engedélyezve.

## Main / előző kiadás – ellenőrizendő pillanatkép

- #470 merge és telefon/Wear APK+AAB előkészítés korábban jóváhagyva: `1fe05a398223cba8544ee333132b75ea74de911a`,
  1.5.10, telefon 282800 / Wear 282802. Új teljes main CI + persistent signing állapotát ellenőrizd;
  Play feltöltés nem engedélyezett, fizikai vizuális ellenőrzés nyitott.
- #466: nyolc kontrasztos paletta; #467: külső import ikon a Naplóban.
  Magyar Play változásnapló: Megújult mind a nyolc kontrasztos téma, jobban elkülönülő felületekkel.
  A Naplóban külön ikon jelzi a külső forrásból importált edzéseket.
- #468/#471 nem része a 2828 csomagnak; külön munkát ne oszd ki újra, az aktuális PR-listát nézd.
- Korábbi bizonyítékok, verziók, release-korlátok és nyitott készülékes ellenőrzések:
  [archív átadó](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md), csak releváns szakasz keresésével.
