# FIXES 205 – átadó a maradék nyelvhez (id) és a Wear-fordításhoz

Indulás: [AGENTS.md](../AGENTS.md) → ez a fájl → [FIXES_205_gyujto.md](FIXES_205_gyujto.md). Saját ág `main`-ről.
Előtte nézd meg, hogy az `id` nem került-e már be: `ls app/src/main/assets/i18n/` és a nyitott PR-ok.

## Állapot (2026-12-17)
- Mainen: hu/en/de/ro beépített + 15 overlay: es, fr, it, pt, pl, nl, cs, sk (#595), hr, sv, tr, uk, ja, ko, zh (#596).
- Hátra: **id** (indonéz; Android-mappa `values-in`, a `gen_res.py` kezeli). A választó (`AppLanguageOptions`)
  már ismeri, csak a `SHIPPED`-ből hiányzik.
- Később: Wear (óra) szövegek – az óra most a 4 beépített nyelvet használja; külön feladat, előbb terv.

## Egy nyelv hozzáadása (lépések)
1. Katalógus friss? `python3 -I tools/i18n/extract_en.py` → ha a szám eltér a `app/src/i18n/source_en.json`-tól,
   `--write`, és a meglévő 14 táblát is ki kell egészíteni az új kulcsokkal (check_lang megmutatja: `missing`).
2. Fordítás: a `source_en.json` kulcsai (angol forrás) → `<kód>.json` (angol → fordítás). A kulcs mellett
   `f` (forrásfájl) és `hu` (magyar eredeti) kontextus. Darabolás ~273 kulcsonként, alagensenként egy nyelv
   (Sonnet, medium; egyszerre max. 2). **Igazítás-visszhang kötelező**: soronként
   `index¦kulcs első két szava¦fordítás`, szkript ellenőrzi a kulcs elejét (szomszédsor-csere volt a fő hiba).
3. Ellenőrzés: `python3 -I tools/i18n/check_lang.py <kód>.json` → `OK | translated N of N`
   (helyőrzők {n}, szélső szóköz, sortörés-szám, nincs ismeretlen kulcs). Szúrópróba a `es.json`-nal.
   Ismert csapdák (kézzel nézd meg): `Watch on` = „az óra mér” (nem „nézd meg”), `Watch!` = óra, `Late` = késik,
   `Home` = kezdőlap (programnévben „otthoni”), `Cycle` = kerékpár (GPS), `Running` = futás (tevékenység),
   `In progress` = folyamatban (élő sáv), `Undo` ≠ `Cancel`, hónap/nap rövidítés nagybetűvel.
4. Beírás: `app/src/main/assets/i18n/<kód>.json` a `es.json` kulcssorrendjében, soronként `"k":"v"` (lásd a meglévőket).
5. `I18nOverlay.SHIPPED` bővítése az `AppLanguageOptions.known` sorrendjében (… ja, ko, zh, **id**),
   `app/src/main/res/xml/locales_config.xml` ugyanabban a sorrendben (`id`).
6. `python3 -I tools/i18n/gen_res.py` → `values-in`; `--check` → `stale: none`.
7. Docs: `FIXES_205_gyujto.md` nyelvlista, HANDOFF rövid sor. Draft PR, CI, nyers XML (`trainpilot-jvm-test-reports`).
   Merge és aláírt build csak a felhasználó engedélyével (aláírt APK csak `main`-ről készül).

## Tesztek, amelyek őrzik
`Fixes205I18nOverlayTest` (SHIPPED = assets = values-xx, teljes táblák, formátum-specifikátorok, angol ágak
őre), `Fixes204SystemLocaleRegressionTest` (locales_config = `AppLanguagePreference.SUPPORTED` sorrendben).
Helyben nincs Gradle; csak a fenti python ellenőrzések.

## Nyitott minőségi pontok
- Gépi fordítás, anyanyelvi átnézés nélkül; készüléken nem ellenőrzött (szöveghossz, gombok, Wear).
- A „Hi, Levente!” típusú tesztszöveg a katalógusban van – a név ne fordítódjon.
- `Other phone languages use English` szöveg pontatlan lett (a szállított nyelvek automatikusan is mennek) –
  külön, jóváhagyott szövegváltozás kell hozzá.
