# TrainPilot – aktuális átadás (2026-11-30)

**Indulás: [AGENTS.md](AGENTS.md)**. Innen minden modell a saját profilját és a közös munkarendet éri el.
Kódmunka: [CODEMAP](docs/CODEMAP.md) releváns része → célzott forrás/teszt. Ez a lap állapot, nem engedély.
Régi teljes átadó: [archív pillanatkép](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md).

## Main – 1.5.11 / 2829, jóváhagyott páros verziófrissítés

- A felhasználó jóváhagyta a #473 main merge-et, majd a widget újdonsága miatt mindkét verzió frissítését
  a main buildből: 1.5.11, telefon 282900 / Wear 282902, a meglévő release-séma szerint.
- [#473](https://github.com/fuloplevente1998/Native-AI-Studio/pull/473) merged:
  `ef247b6e6ab23c13ae49259523bc7069b76eefe0`. A PR CI [46465514714](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46465514714)
  7/7 sikeres a `9fc3047` headen; [main CI 46466760873](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46466760873)
  sikeres a merge SHA-n, 1.5.10 forráson. Az ehhez tartozó [signing 46467763614](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46467763614)
  a verziófrissítés előtti állapot, nem 1.5.11 bizonyíték.
- Widget: launcher méret, mentett paletta, edzés/pihenő a meglévő natív állapotból,
  Chronometer, edzés nélkül Edzés fül; natív állapot- és RemoteViews-regresszió.
- #474: opak palettafüggő alap a térkép fejléc/mérőszám/vezérlő és GPS-hiba körül;
  közös Liquid térképstílus-választó, körvonalas GPS indítógomb; célzott regresszió.
- Egységes agent belépés, közös workflow, külön profilok, rövid HANDOFF és célzott CODEMAP mainen.
- Új verzióforrás: csak a két Gradle-verzió és ez az átadó változik; alkalmazáslogika, signer és workflow változatlan.
  Következő: a 2829-es main SHA teljes CI-je és automatikus persistent signing, telefon/Wear APK+AAB pár,
  nyers XML, verzió, signer, hash ellenőrzése. Play-feltöltés nincs engedélyezve.
- Fizikai Samsung launcher méretezés, témafrissítés, háttérből megnyitás, pihenő/szünet és valódi Maps
  sötét/világos stílus, aktív/kész állapot, érintések függők; zöld CI nem fizikai elfogadás.

## Előző kiadás – 1.5.10 / 2828

- #470: `1fe05a398223cba8544ee333132b75ea74de911a`, telefon 282800 / Wear 282802.
  #466 nyolc kontrasztos paletta; #467 külső import ikon a Naplóban.
- Magyar Play változásnapló: Megújult mind a nyolc kontrasztos téma, jobban elkülönülő felületekkel.
  A Naplóban külön ikon jelzi a külső forrásból importált edzéseket.
- #468/#471 nem része a 2828 csomagnak; külön munkát ne oszd ki újra, az aktuális PR-listát nézd.
- Korábbi bizonyítékok, verziók, release-korlátok és nyitott készülékes ellenőrzések:
  [archív átadó](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md), csak releváns szakasz keresésével.
