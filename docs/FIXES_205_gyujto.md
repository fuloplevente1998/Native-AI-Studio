# FIXES 205 – további app-nyelvek (overlay az angolra) + nyelvválasztó A

Felhasználói kérés: 15–20 nyelv; jóváhagyott mockup **A** (egy „Az app nyelve” sor → kereshető lista).

## Működés
- A magyar, angol, német, román marad beépítve (`AppLanguage` 4 elem). Minden további nyelv egy tábla:
  `app/src/main/assets/i18n/<kód>.json` = angol forrásszöveg → fordítás. Ilyenkor az app angolul fut, és
  minden angol szöveg az `I18nOverlay.en()`-en megy át (pontos egyezés → `{n}` sablon → angol marad).
- Forráskatalógus: `app/src/i18n/source_en.json` (`tools/i18n/extract_en.py`; 2729 szöveg, 198 sablon).
  Ellenőrző: `tools/i18n/check_lang.py`. Android-erőforrások: `tools/i18n/gen_res.py` → `values-<kód>`.
- Tárolás: `language` (hu/en/de/ro alap, régi olvasók változatlanok) + `languageOverlay205`; teljes kód
  `languageCode`; mentésben `languageCode205`. Régi mentés a régi módon áll vissza.
- Szállított nyelvek: es, fr, it, pt (BR), pl, nl, cs, sk (#595), majd hr, sv, tr, uk, ja, ko, zh, id (2. kör) – mind a 20 nyelv.
  A választóban az jelenik meg, aminek a táblája bekerült (`I18nOverlay.SHIPPED`).
- `locales_config.xml` = a választható nyelvek (Android 13+ rendszermenü).
- Szándékosan nem fordított: szerkesztő-piszkozatok (program-, saját gyakorlat-szerkesztő), hogy mentéskor ne
  íródjon fordítás az adatba; videó-hibaszövegek; az óra (később).

## 2. kör
- Az élő sáv állapota angolul „In progress” (korábban „Running”, ami a futás tevékenységgel egy kulcson osztozott).
- A választó címe és keresője („App language”, „Search language”) bekerült a katalógusba.

## Tesztek
- Új: `Fixes205I18nOverlayTest` (keresési szabályok, teljes táblák, erőforrás-egyezés, tárolás/mentés, bekötés,
  őr az angol ágak megkerülése ellen).
- Szándékos módosítás (új dizájn): `Fixes202LanguageRegressionTest` (fr → fr; a sor nyitja a listát),
  `NativeFirstLaunchGateRegressionTest` (a sor nyitja a listát, onnan EN).

## Nem ellenőrzött
- Készüléken nem futott; a fordítások gépi minőségűek, anyanyelvi átnézés nélkül.
