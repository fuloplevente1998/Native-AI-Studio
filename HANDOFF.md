# TrainPilot – aktuális átadás (2026-11-30)

**Indulás: [AGENTS.md](AGENTS.md)**. Innen minden modell a saját profilját és a közös munkarendet éri el.
Kódmunka: [CODEMAP](docs/CODEMAP.md) releváns része → célzott forrás/teszt. Ez a lap állapot, nem engedély.
Régi teljes átadó: [archív pillanatkép](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md).

## Aktív vizuális pilot – #477

- [#477](https://github.com/fuloplevente1998/Native-AI-Studio/issues/477), ág `ci/visual-preview`, alap #476 HEAD `37e771fc0272299670b459b505ca40297f5bf0fb` (zöld CI 46489467750). Kód/workflow SHA `2b016b565b1d927e15d60449f7ca49901151417c`.
- Külön emulátoros workflow, debug-only host és instrumentáció, 15 valódi PNG + SHA/manifest. Widget fixture nem live edzés; host nem launcher. App friss indítás; paletta/nyelv a widgetre.
- Ellenőrzés: forrás elkészült, első emulátoros futás és képek még nem igazoltak. Külön stacked draft PR #476-ra; default branch merge után manuális indítás. Helyi worktree és közvetlen workflow-dispatch nem elérhető. Meglévő regressziós/release kapu érintetlen. [Leírás](docs/VISUAL_PREVIEW.md).

## Aktív dizájnjavítás – #475 (widget)

- [#475](https://github.com/fuloplevente1998/Native-AI-Studio/issues/475), ág [design/475-widget](https://github.com/fuloplevente1998/Native-AI-Studio/tree/design/475-widget), kód/teszt SHA `2f04df2e2bfd992a01dc95ff319496a4ccc015ad`; alap `dc0a4d0d6c393597fea61bbd7ea3014e3a730ec0`.
- Külön magas RemoteViews elrendezés, palettafüggő kitöltött CTA, nagyobb ikon és stopper, keskeny/széles fallback; változatlan natív állapot és megnyitási útvonal.
- Teszt hozzáadva: ténylegesen mért RemoteViews elrendezés, négy nyelv, két paletta, élő időalap. Az első PR CI (46477867346, HEAD 65515448) 5/7 job: phone-a 576 tesztből 2 failure, 0 error (widget); a nyers phone-a artifact SHA-256 egyezik. Célzott javítás: fix gombmagasság, kisebb betűméretek, natív Robolectric fontmérés, változatlan elférési ellenőrzések. Az új SHA CI-je még nem igazolt; fizikai Samsung launcher elfogadás függő.
- GitHub-ág izoláció, helyi worktree nem elérhető. [Draft PR #476](https://github.com/fuloplevente1998/Native-AI-Studio/pull/476). Következő: a draft PR pontos HEAD-jén CI és review, majd Samsung méret/téma/aktív-pihenő/szünet ellenőrzés. Main merge, verzióemelés és kiadás nincs engedélyezve.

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
