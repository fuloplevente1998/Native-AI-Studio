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

## Wear (óra) – ugyanaz a 16 overlay nyelv (ág: `fix/wear-i18n-205`)
- Az óra az óra saját rendszernyelvét követi (nincs telefonos nyelvküldés/szinkron). Új `WearOverlay`
  (wear modul): `init(context)` a `MainActivity.onCreate`-ben és a `WearGpsRouteService193.onCreate`-ben;
  ha az óra nyelve a 16 overlay egyike, betölti a `wear/src/main/assets/i18n/wear_<kód>.json` táblát.
  Kulcs = magyar szöveg (eltérés a telefontól, ahol angol a kulcs); keresés: pontos egyezés → szám-sablonos
  egyezés (`%d` számokra, tizedesvessző is). Nincs találat → a meglévő hu/en/de/ro logika változatlanul fut.
- Katalógus: `wear/src/i18n/source_wear.json` — 448 egyedi szöveg (magyar kulcs + angol forrásoszlop),
  generátor/audit: `tools/i18n/extract_wear.py` (audit: 0 lefedetlen literál). Ellenőrző:
  `tools/i18n/check_wear.py` — mind a 16 nyelv: `OK | translated 448 of 448`.
- Bekötés: minden meglévő mechanizmus előbb az overlayt kérdezi — `wearText()`/`wearFormat()`
  (a komponens-szabályokkal: „Adat”, „Sorozat”, „sorozat kész”, „gyakorlat”), GPS-, Ownership-, Menu216-,
  SaveSync- (a dinamikus szöveg `%d`-mintára alakítva, a 4 beépített nyelven ekvivalens eredménnyel),
  FinishPreview-, WorkoutV2-, PulseLine-, CalendarLayout- (hétcímke + napnevek), DailyHealthScreen- és
  HomeDashboard-táblák; a nyers literálok a megjelenítési ponton fordítódnak (toastok, értesítés,
  állapot- és naplósablonok, csempe-/glance-feliratok).
- Szándékosan NEM fordított: állapotban tárolt/egyeztetett szövegek — a `WearHealthFutures`
  hiba-egyeztető kulcsszavai, a `WearHealthService` tárolt hibaüzenetei és a `WEAR_LOCATION_*` állandók
  (ezek csak megjelenítéskor fordítódnak), a `WatchHomeStore` „/láb”, „/kar” azonosítói, kommentek.
  A meglévő tesztek által magyarul várt függvénykimenetek (`wearRecordingStatus`, `wearMeasuredTotals`,
  `wearHomeDashboardState`) magyarul maradnak; a fordítás a megjelenítési helyen történik.
- Teszt: `WearI18nOverlay205Test` (SHIPPED = assetfájlok = teljes táblák; keresési sorrend; nyelvi hatókör;
  beépített fallback).
- Javítás az első CI-futás után: a `WearTouchCopy189.language` átalakításakor lemaradt egy záró `}`
  (compile-hiba a wear modulban: JVM wear-shared + R8 wear piros); pótolva, a többi ellenőrzés változatlan.
- Javítás a #1317 CI-futás után (JVM phone-a, `Fixes202HungarianLiteralGuardTest`): három helyen a magyar
  kulcs közvetlen `WearOverlay.tr(...)` hívásba került, központi táblakulcs és guard által ismert kontextus
  nélkül (`"%d. hét"` – WearCalendarLayout, `"Beáll."` – WearHomeDashboard, `"Mérés indul…"` –
  WearWorkoutHandoverHr). A három hívás most a központi `wearText` úton megy (az maga kérdezi előbb az
  overlayt), a kulcsok a korábbi kézi fallback értékeivel bekerültek a `wearTranslations` táblába;
  a guard változatlan, a baseline nem bővült.

## Nem ellenőrzött
- Készüléken nem futott; a fordítások gépi minőségűek, anyanyelvi átnézés nélkül.
<!-- CI újraindítás a WearTouchLock189 szintaxisjavítás után (2026-12-17) -->
