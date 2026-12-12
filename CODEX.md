# TrainPilot Native – Codex / ChatGPT profil

Kizárólag eszközspecifikus profil. A kötelező közös belépési pont [AGENTS.md](AGENTS.md),
a végrehajtás [docs/AGENT_WORKFLOW.md](docs/AGENT_WORKFLOW.md). Ha közvetlenül ezt kaptad,
előbb olvasd az AGENTS.md-t. Alagent nem indít új alagentet saját döntésből.

## Modell és thinking – Codex / ChatGPT (2026-11-30)

A fő koordinátor felhasználói preferenciája **GPT-6.2 Sol / High**.
A **High a szigorú felső határ**: Extra High, `xhigh`, vagy bármely High fölötti
effort nem megengedett; külön indoklással sem. Lefelé válassz olcsóbb modellt
vagy kisebb effortot, amíg az eredmény biztonságosan ellenőrizhető.

| Feladat | Modellpreferencia | Thinking |
| --- | --- | --- |
| Fő koordináció, architektúra, integráció, végső review | GPT-6.2 Sol | High |
| Nehéz debug, szinkron, ownership/restore/CI-verseny | GPT-6.2 Sol | High |
| Összetett, de jól körülhatárolt implementáció | Sol | Medium |
| Ismert kódjavítás, UI, célzott teszt | Terra | Medium |
| Keresés, célzott fájlfeltárás, státusz, dokumentáció | Luna | Low / Light |

A fenti nevek felhasználói modellpreferenciák, nem garantált API-azonosítók.
Csak ténylegesen támogatott modell/effort paramétert használj; ne találj ki
modell-ID-t, ne állíts be nem létező értéket. Ha egy preferált modell nem
választható, az elérhető, megfelelő képességű alternatívát használd a High
határon belül, és jelezd az eltérést. Ha a fő modell/effort csak a felületen
állítható, ne állítsd, hogy agentként átállítottad vagy kiolvastad. Ha az
effortkorlát nem biztosítható, ne indíts olyan agentet. Az alagentekhez, ha
támogatott, add meg ténylegesen az engedélyezett modell/effort paramétereket.
A választott és a ténylegesen igazolható kiosztást külön kezeld.
Nehéz lépés után térj vissza alacsonyabb szintre, ahol ez lehetséges.

## Codex-specifikus kontextus és kvóta

- **A Codex kvótáját nem tekintjük az agent számára láthatónak.** Ne kérj
  kötelező százalékos limitet, ne futtass fiktív `/usage` parancsot, ne becsülj
  kitalált token-, ár- vagy kvótaértéket. Ha a környezet valós használati adatot
  ad, csak azt közöld; egyébként: „kvóta nem látható”. A felhasználó által
  külön megadott idő-, feladat- vagy költségkeretet tartsd be, ha mérhető.
  Alapértelmezésben nincs mesterséges számszerű limit: célzott kontextus,
  ésszerű modellválasztás, kevés agent és összevont ellenőrzés a költségkontroll.
  Valós limitjelzésnél vagy kifejezett megállításnál őrizd meg a munkát,
  ne indíts új feladatot; rögzítsd a folytatási pontot.
- Ne olvasd újra szükségtelenül a változatlan fájlokat; módosult vagy integrációhoz
  szükséges forrást viszont ellenőrizz újra. Ne tölts be teljes build outputot,
  generált fájlokat, lockfile-okat vagy archívumot, ha nem releváns. A stabil
  szabályokat ne módosítsd munkamenetenként cache-optimalizálás címén.

Független reviewernek csak a követelmény, diff, releváns szerződés és bizonyíték kell.
Ha támogatott, használj minimális kontextust (például `fork_turns="none"`).
A modellpreferenciák nem modell-ID-k. Ténylegesen igazolható kiosztást jelents, ne ígértet.

## Tokentakarékos alapbeállítás (2026-12-12)

Részletek és minta `~/.codex/config.toml`: [docs/CODEX_TOKEN_SAVING.md](docs/CODEX_TOKEN_SAVING.md).

- Alapértelmezett effort **Medium**, Low egyszerű dokumentáció/keresés esetén; High csak a fenti táblázat
  nehéz sorainál, és a feladat után vissza lejjebb.
- Nagy fájlt ne olvass végig: `docs/CODEMAP.md` (~42 KB) és `docs/AGENT_WORKFLOW.md` (~20 KB) esetén
  `rg -n` és csak a releváns szakasz. A HANDOFF.md-ből az aktuális állapot elég.
- Válasz: Módosítva / Teszt / GitHub / Következő lépés, néhány sor. Nincs bevezető, nincs kérés-visszaismétlés.
- Hosszú terminálkimenet: `| tail -n 30`; hibás tesztet külön futtass újra.
- Új feladat új munkamenetben; hosszúra nőtt munkamenetnél `/compact`, a folytatási pont a HANDOFF.md.
