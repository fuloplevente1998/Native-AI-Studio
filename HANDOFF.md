# TrainPilot – aktuális átadás (2026-12-05)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és nyitott készülékes ellenőrzések: [előző átadó](docs/archive/HANDOFF_2026-12-05_PRE_1.6.0.md).

## 1.6.0 / 2833 – közös integráció

- A `release/1.6.0` ág alapja `0e1d8e1e`. Gyakorlatkönyvtár [#491](https://github.com/fuloplevente1998/Native-AI-Studio/pull/491) `5abadaf0`, offline lejátszó [#492](https://github.com/fuloplevente1998/Native-AI-Studio/pull/492) `449bbd84`, videócsere és YouTube [#495](https://github.com/fuloplevente1998/Native-AI-Studio/pull/495) `48f55f9d`.
- A telefon 140 offline klipet és posztert csomagol. Frissült az ülő csigás evezés, az egylábas román felhúzás és a fordított evezés klipje. A YouTube-gomb a korábban társított konkrét videót ugyanabban az ablakban nyitja. Szűk soroknál a forrásválasztás a lejátszóban érhető el. A hat keresőlinkhez nincs beágyazott videógomb.
- A fő izomcsoportok közvetlenül szűrnek. Az Izomtérkép külön ablak, választás után az aktív izom a vízszintes sávba kerül. A segédizmok saját sort kapnak, a felszerelés menü témakövető.
- Telefon `283300`, Wear `283302`, mindkettő `1.6.0`. [Kiadási szöveg négy nyelven](docs/play-release-notes/1.6.0.md).
- A #491 és #495 saját teljes CI-je sikeres. A [videós emulátorfutás](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/47514397859) normál és Liquid témán ellenőrizte a lejátszót. A main teljes CI-je után az automatikus aláírás és a GitHub Release adja át a négy csomagot.
- Fizikai vizuális ellenőrzés függő. A `kb-halo` következő renderjavítása a [külön Exercise Lab PR-ban](https://github.com/fuloplevente1998/TrainPilot-Exercise-Lab/pull/2) folyik. Az előző, csomagolt halo klip van az alkalmazásban.
