# TrainPilot 1.8.4 – sok függő nap a Health Connect szinkronban

Tulajdonosi észrevétel (2026-12-26). Verzió: **1.8.4** – telefon `288900`, Wear OS `288902` ([Play-szövegek](play-release-notes/1.8.4.md)). A javítás kódja a `2deafe4` commiton zöld a GitHub Actionsben (futás `51931183426`, 1941 teszt, 0 hiba, 0 kihagyás). A készülékes próba még hátravan.

| # | Hiba | Javítás | Teszt | Készülékes próba |
| --- | --- | --- | --- | --- |
| 1 | 530 nap fölött a szinkron az első nap olvasása előtt leállt. Egy függő nap sem fogyott el, ezért a következő szinkron is ugyanúgy hibázott. | 530 nap fölött a friss napok és futásonként 100 régebbi függő nap olvasódik be, a többi megjelölve marad. 530 napig a működés változatlan. | `HealthSyncBacklogRegressionTest` (500, 501, 531, 1200 nap) | Szinkron sok régi, utólag érkező adattal |
| 2 | Egy tartósan hibázó régi nap miatt a változás-token sosem lépett tovább. | A token akkor léphet, ha minden friss nap beolvasva, a kimaradt régebbiek pedig a naplóban megjelölve vannak. A következő köteg az előző alatt folytatódik, így a hibázó napok nem állják el a többit. | `HealthSyncBacklogRegressionTest` | – |
| 3 | A nap olvasása törölte a függő jelölést, mielőtt a külső edzések importja befejeződött. Ha a felhasználó ekkor lépett ki, a jelölés elveszhetett. | Megszakadt olvasásnál a jelölés visszakerül. | `HealthSyncBacklogRegressionTest` | Kilépés az appból szinkron közben |

- Amíg van hátralék, az állapotsor ezt írja: „a friss napok szinkronja kész; a régebbi napokat a következő szinkronok olvassák be” (mind a 20 nyelven). Hibánál továbbra is a hibaüzenet látszik.
- Csak Health Connect, Android 14-től. Samsung Health és régebbi Android nem használ függő napokat.
- Fennmaradó rés: ha a rendszer a két írás között magát a folyamatot állítja le, a jelölés elveszhet.

## Átnézés utáni javítások (2026-12-30, a #629-re épül, verzióemelés nélkül)

| # | Hiba | Javítás | Teszt | Készülékes próba |
| --- | --- | --- | --- | --- |
| 1 | lb/mi választásakor is kg/km látszott: rekordlista, testsúlymentés üzenete, privát fotók, külső edzések távja; órán a menü „Súly” gombja és a pihenő „következő” sora. | A kijelzés a választott egységet követi. A tárolt adat és a metrikus szöveg változatlan. A 0,1 kg-ra kerekített mentett rekord fél fontra igazodik, ha a kerekítésen belül van (45,4 kg → 100 lb). | `MeasurementUnitsRegressionTest` (az órás két hely csak kódból ellenőrzött) | lb-ben edzés az órával, rekordlista |
| 2 | 37 telefonos szöveg és egy órás szöveg angolul jelent meg a 16 kiegészítő nyelven. | Pótolva mind a 16 nyelven, a már nem használt kulcsok törölve. A CI `extract_en.py --check` lépése elbukik, ha új szöveg kimarad. | CI-lépés, `Fixes205I18nOverlayTest`, `WearI18nOverlay205Test` | – |
| 3 | A mértékegység-választás nem került a biztonsági mentésbe. | `settings.measurementUnits` a mentésben. Régebbi mentésnél a készüléken beállított egység marad. | `AuditPreferencesBackupRoundtripTest` | Mentés lb-vel, visszaállítás |
