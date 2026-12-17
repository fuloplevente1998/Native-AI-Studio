# FIXES 201 – egészség-szinkron szövegek nyelve, Health Connect diagnózis

Forrás: két felhasználói visszajelzés (angol nyelvű telefon, 1.7.14 körüli build). Engedélyek: Health Connect 17/17.

## Hibák
1. **Magyar szöveg angol felületen:** a „Források, óra és szinkron” lapon „Health Connect: szinkronizálás…” és
   „Health Connect • olvasási hozzáférés engedélyezett”. Ok: a szinkron állapotüzenetei (fut, kész, részleges, sikertelen,
   nem indult el + az okai), a szolgáltató-állapot és a Health Connect olvasási diagnózis szövege fixen magyar volt.
2. **„Utolsó adatolvasás” nyers ISO-idő** (`2026-12-16T22:23:17.560371Z`) a „Last successful sync” helyi formátuma helyett.
3. **Üres csempék, néma diagnózis:** az olvasás lefutott (23:23), de a Mai állapot minden csempéje „—”. Ha a nap csak
   más mezőt hozott (pl. teljes kalória vagy súly), a diagnózis `DATA_PRESENT` volt, és a képernyő semmit nem mondott.

## Javítás (csak szöveg és diagnózis; szinkron, engedély, tárolt adat nem változott)
- `rf/HealthSyncText.kt`: minden szinkron-állapotsor és a 7 tiltási ok (`NativeHealthForegroundAdmission.Block`) 4 nyelven;
  a magyar szöveg szó szerint a régi. Hívók: `HealthDashboardViewModel.kt`, `MainActivity.kt`.
- `HealthSyncText.readAt`: az olvasási idő helyi `yyyy.MM.dd. HH:mm` formában, mint az utolsó sikeres szinkron.
- `HealthConnectReadDiagnosis`: `describe(diagnosis, language)` 4 nyelven; új `CORE_DATA_MISSING` állapot, ha nincs lépés,
  aktív kalória, pulzus, nyugalmi pulzus, alvás, edzés vagy pulzussor. A `hasMeasurements` jelentése nem változott.
  A szöveg megmondja, mit ellenőrizzen: a forrásalkalmazás (pl. Samsung Health, Google Fit) megosztja-e ezeket a Health Connecttel.
- Teszt: `Fixes201RegressionTest.kt` (5 teszt).

## Nem bizonyított / következő
- A felhasználónál az üres csempék valószínű oka, hogy a forrásalkalmazás nem írja az adatokat a Health Connectbe
  (Samsung telefonon: Samsung Health → Beállítások → Health Connect; vagy a TrainPilotban a Samsung Health közvetlen szinkron).
  Ezt csak a felhasználó készülékén lehet ellenőrizni; az új diagnózissor a következő buildben megmutatja.
- Ha a „Syncing…” hosszan megmarad, az külön hiba; ehhez a felhasználótól kell időtartam vagy képernyőfelvétel.
