# TrainPilot Native – Claude Code profil

@AGENTS.md

A közös szabályok forrása [AGENTS.md](AGENTS.md) és [docs/AGENT_WORKFLOW.md](docs/AGENT_WORKFLOW.md).
Ez a fájl csak a Claude-specifikus modellt és munkamenetet rögzíti; a CODEX.md nem vonatkozik Claude-ra.
Változó állapot: [HANDOFF.md](HANDOFF.md). Stabil utasítást csak tartós szabályváltozáskor módosíts.
Ha az importot a környezet nem tölti be, olvasd el az AGENTS.md-t célzottan.

## Modellválasztás és delegálás

- Modellválasztás: fő munkamenet Sonnet 5.5 (high) – docs/FIXES/HANDOFF, egyértelmű CI-javítás,
  build/aláírás-ellenőrzés, kis UI jóváhagyott mockup után. Opus 5.5 alagens (alapból medium, high csak
  kivételesen): glass motor/shader/kontraszt, telefon–óra szinkron (ownership/epoch/tombstone),
  adatvédelem/migráció, refaktor. Haiku 5.5 alagens (low/medium): csak olvasó/gépies munka – `rg` keresés,
  CI-napló és JUnit XML összesítés, hash/verzió/aláíró ellenőrzés, fájllista; kódot, tesztet, adat- vagy
  szinkronszabályt NEM ír.
- Alagens-munkarend: egyszerre EGY alagens fut (nincs párhuzamos írás ugyanazon az ágon). Ha szükséges és engedélyezett, sorrend: megvalósító
  (Opus/Sonnet) → független átnéző alagens a diffre (más modell/új kontextus; csak olvas, hibát jelez) →
  Haiku ellenőrző (nyers XML számok, hash, verzió, aláíró). Minden alagens a végén leírja, mit változtatott és
  mit nem tudott ellenőrizni. Írás előtt friss ág/HEAD ellenőrzése; csak a jóváhagyott integrációs mód, nincs automatikus merge.

- A fenti nevek felhasználói preferenciák, nem garantált modell-ID-k; csak ténylegesen támogatott
  modell/effort paraméter használható. High a plafon; eltérés esetén jelentsd a tényleges kiosztást.
- Haiku csak olvasó/gépies ellenőrző, nem implementáló. Egyidejűleg egy alagent; másik független
  munkamenet fájljaihoz nem nyúlhat. Modellváltás vagy alagent indítása nem állítható be, ha az eszköz nem támogatja.
- A Claude saját scratchpad/Playwright/SendUserFile használata opcionális eszköz a jóváhagyásra váró mockuphoz,
  nem a natív készülékteszt helyettesítője. Ha az eszköz hiányzik, jelezd.

## Válaszformátum
Módosítva / Teszt / GitHub / Következő lépés – röviden, magyarul, telefonon olvashatóan.
