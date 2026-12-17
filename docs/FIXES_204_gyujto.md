# FIXES 204 – rendszer szintű nyelvválasztó (Android 13+)

Felhasználói kérés: „A rendszerszintű nyelvválasztót kérem.” Az app felülete nem változik.

## Mit lát a felhasználó
- Android 13+: Beállítások › Alkalmazások › TrainPilot › Nyelv. A menüben pontosan a 4 beépített nyelv
  (magyar, angol, német, román) és a „Rendszer alapértelmezése” szerepel. Más nyelvet a menü nem kínál,
  mert a rendszer nem fordít: csak azt a nyelvet tudja beállítani, amit az app tartalmaz.
- „Rendszer alapértelmezése” = az app „Telefon nyelve” kapcsolója (FIXES 202). Egy választott nyelv = kézi választás.
- A két választó mindig ugyanazt mutatja: amelyiket utoljára állították, az érvényes.
- Android 12 és régebbi: nincs rendszermenü, csak az appon belüli választó (változatlan).
- Nyelvváltáskor az Android újraépíti a képernyőt (rövid villanás); a megnyitott oldal és az adatok megmaradnak.

## Szabályok (`SystemAppLocaleSync`)
- Az app DataStore-beállítása marad a felület nyelvének forrása. `systemAppLocale204` = amiben a két oldal utoljára egyezett.
- A rendszerérték eltér tőle → a felhasználó a menüben váltott → az app átveszi (ugyanaz az írási út, mint a választónál).
- Különben az app értéke tér el → a rendszerbe kerül; a jelölő csak visszaolvasott (ellenőrzött) beállítás után lép.
- Frissítés után az első egyeztetés az app nyelvét írja a menübe, így meglévő felhasználó nyelve nem változik.
  Kivétel: ha a menüben már kifejezetten választott nyelvet, az érvényes. Első indítási állapot előtt nincs semmi.
- Futás: minden `onResume` és minden app-oldali nyelvváltozás (választó, bevezető, visszaállítás) után; sorba rendezve.
- Play-telepítés: `bundle { language { enableSplit = false } }`, hogy a telefonon nem használt nyelv erőforrásai is
  meglegyenek (különben a választott nyelv Android-szövegei – értesítések, alkalmazásnév – hiányoznának).

## Teszt
- `Fixes204SystemLocaleRegressionTest`: tagleképezés, döntési tábla, írási út, store ↔ rendszermenü oda-vissza
  (Robolectric `LocaleManager`), menü = `AppLanguagePreference.SUPPORTED`, manifest, bundle, bekötés.

## 170 nyelv?
A rendszermenü nem fordít. Minden új nyelvhez az app összes szövegét le kell fordítani (kb. 670 `strings.xml` sor,
~660 `tr(...)` hívás és a státusztáblák), ellenőrizni a hosszú szavakat/elrendezést, jobbról balra író nyelveknél
tükrözni a felületet. Gépi fordítás csak külön projektként, erőforrásfájlokba szervezés után lenne kezelhető.

## Ellenőrzés
- Helyben statikus ellenőrzés; Gradle/JVM csak CI. Készüléken (Android 13+ menü, újraépülés) NEM ellenőrzött.
