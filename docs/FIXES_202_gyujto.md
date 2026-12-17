# FIXES 202 – telefon nyelve + beégetett magyar szövegek

Forrás: felhasználói visszajelzés (angol telefonon magyar szövegek), felhasználói kérés: „az app felismeri a
telefon nyelvét”, „égetett magyar szövegre is át kell nézni az appot”. Nyelvválasztó: jóváhagyott mockup **A**.

## 1. „Telefon nyelve” mód
- 4 beépített nyelv marad (hu/en/de/ro); nincs futásidejű gépi fordítás. Más telefonnyelv → angol.
- Friss telepítés (első indítás, nincs mentett nyelv): automatikus mód, a telefon nyelvén indul.
- Meglévő felhasználó: hiányzó jelző = kézi mód, a mentett (alapból magyar) nyelv marad a frissítés után.
- Kézi nyelvválasztás mindig kikapcsolja az automatikus módot. Kikapcsoláskor a látott nyelv marad.
- Mentés/visszaállítás: `settings.languageAuto202`; régi mentés a benne lévő nyelvet kézi választásként állítja.
- Felület (Beállítások + bevezető Nyelv lépés): „Telefon nyelve” kapcsolósor a 4 nyelv fölött; bekapcsolva
  „Automatikus · most: …” és „Más nyelvű telefonon angol”, a nyelvsor halványított, a felismert nyelv jelölt.
- Kód: `rf/data/store/AppLanguagePreference.kt` (kulcs `languageAuto202`, `effective`, `refreshSystem`),
  `TrainPilotSettingsStore` (`settingsFlow` = DataStore + rendszernyelv, `setLanguage(…, auto)`,
  `setOnboardingAppearance(…, languageAuto)`, `initializeOnboardingForMigration(…, phoneLanguageForFreshInstall)`),
  `LegacyWebViewMigrator` (export + friss telepítés), `StudioLanguageSelector` (`auto`, `onSelectAuto`),
  `VmAppearance.selectLanguageAuto`, `rf/MainActivity` (`refreshSystem` az `onResume`-ban).
- Az óra továbbra is az óra saját nyelvét követi (változatlan).
- Nem készült: Android 13+ rendszerszintű „Alkalmazás nyelve” menü (`localeConfig`) – a mockup említette, külön döntés.

## 2. Beégetett magyar szövegek
- Felmérés: 3819 magyar ékezetes szövegliterál (telefon + óra + közös). A legtöbb már 4 nyelvű (`tr`, `when`,
  fordítótábla). Az óra `wearText` táblája teljes (1 dinamikus kivétel, szabállyal fedve).
- Javítva (megjelenítési rétegben, a motor szövege és logikája változatlan): `NativeStatusRows202.kt` +164 mondat
  és +10 dinamikus előtag a `NativeStatusText` táblába (edzés-lezárás/elvetés, munkamenet, GPS, stopper,
  adatcsere, felhős fotó/előzmény törlés, mentés-helyreállítás, óra-átadás és óraadatok, Google-szinkron
  lépései, egészség-szinkron és banner üzenetek).
- Új fordító-kimenetek: Google-szinkron lépés (`GoogleCloudSyncCard`, natív `SettingsScreen`), óraadat-kártya
  állapot (`StudioWatchInformationCard`), egészség-szinkron sor (`HealthTabScreen`, `WatchAndSyncScreen`,
  `StudioTodayHeader`). Gyors edzés „… hozzáadva” banner 4 nyelven, a gyakorlat helyi nevével.
- Hátralévő (őrteszt-listában, 312 bejegyzés): óra mérési állapotok/értesítések (`WearRecordingState`,
  `WearHealthService`, óra `MainActivity`), `HealthReadingsProjection` magyarázó szövegek, videó-hibák
  (`InAppVideoPolicy`, `SecureExerciseVideoWebView`), demo adatok, belső kulcsok. Következő körben csökkenthető.

## 3. CI-őr
- `Fixes202HungarianLiteralGuardTest`: új, nem lokalizált magyar literál a telefon/óra/közös forrásban → piros.
  Lista: `app/src/test/resources/fixes202_hungarian_baseline.tsv` (csak csökkenhet; bővíteni tilos).
- `Fixes202LanguageRegressionTest`: nyelvleképezés, friss telepítés, meglévő felhasználó, kézi felülírás,
  bevezető, mentés/visszaállítás, választó felület, bekötések.

## Ellenőrzés
- Helyben: statikus ellenőrzés, a CI-őr Python-tükre (azonos szabályok) 312 bejegyzést ad. Gradle/JVM csak CI.
- Készüléken NEM ellenőrzött: telefon nyelvváltás futás közben (az `onResume` frissít), Liquid kapcsolósor.
- CI 1. kör (678f4929): 213 bukás, mind `ClassFormatError: Too many arguments` a `TrainPilotUiState`-ben (JVM 255 slot).
  Javítás: a `languageAuto` jelző a ViewModel `languageAutoState` folyamába került; a teszt őrzi, hogy a UiState-be ne kerüljön.
