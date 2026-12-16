# TrainPilot Play Console javaslatok — következő build ellenőrzőlista

Készült: 2026-12-15. Alap: Play Console javaslatok a 287400 (1.7.9) kiadáshoz +
a feltöltött `trainpilot-phone-1.7.9-287400.aab` helyi vizsgálata (ELF programfejlécek,
`proguard.map`, `dependencies.pb`) + a main ág `gradle/libs.versions.toml` és
`app/build.gradle.kts` (main már 1.7.11 / 287600, targetSdk 36, AGP 9.5.1).

## 1. „Ellenőrizd az elavult API-k használatát” — nincs teendő

A konzol által felsorolt obfuszkált osztályok a `proguard.map` alapján:

- `jo0` = `androidx.activity.EdgeToEdgeApi26`
- `lo0` = `androidx.activity.EdgeToEdgeApi29`
- `z1` = `androidx.core.view.accessibility.AccessibilityNodeInfoCompat$$ExternalSyntheticApiModelOutline0`

Mindhárom AndroidX könyvtárbelső, SDK-szinthez kötött kompatibilitási kód, nem
TrainPilot-kód. Nem kell és nem is szabad „javítani”; könyvtárfrissítéssel maguktól
változhatnak. Obfuszkáció rendben: 92%, DEX-optimalizálás magas, `mapping.txt` bent van.

## 2. „16 kB-os memórialap-méret” — nem sürgős, de a következő függőségkörben rendezni

Helyi mérés a 287400 AAB-n (arm64-v8a és x86_64):

- A csomagban ABI-nként csak **két** natív könyvtár van:
  `libandroidx.graphics.path.so` (androidx.graphics:graphics-path 1.1.0, NDK r27 bélyeg)
  és `libdatastore_shared_counter.so` (androidx.datastore 1.1.7, NDK r25c bélyeg).
- Mindkettő minden LOAD szegmense **0x4000 (16 kB) igazítású** — az ELF-igazítás
  tehát már rendben van. A figyelmeztetés valószínű oka a régi NDK-val fordított
  prebuilt könyvtár (RELRO-vég 0x6000, nem 16 kB határ), nem a csomagolás.
- A konzol részletezőjében szereplő `libimage_processing_util_jni.so` (CameraX)
  **nincs benne a 287400 AAB-ban** — a telefonapp nem is függ CameraX-tól.
  Ezt nem kell kergetni; ha a konzol újra listázza, a részletező szövegét érdemes
  szó szerint rögzíteni.
- Határidő: a Google útmutatója szerint 2027. február 1-től nem lehet olyan
  frissítést kiadni (API 35+ cél esetén), amely nem támogatja a 16 kB-os lapokat.
  A TrainPilot targetSdk 36, tehát vonatkozik rá, de nem blokkolja a mostani
  éles hozzáférési kérelmet.
- AGP 9.5.1 már bőven a 8.5.1-es minimum felett van; csomagolási oldalon nincs teendő.

Javítási irány a következő függőségfrissítésnél:

- DataStore 1.1.7 → **1.2.1 vagy újabb (pl. 1.3.0)**. A **1.2.0-t kerülni kell**:
  abban a `libdatastore_shared_counter.so` RELRO-igazítása regressziót kapott
  (issuetracker 476745201), 1.2.1-ben javítva.
- graphics-path a Compose BOM-mal jön (jelenleg BOM 2026.11.01 → graphics-path 1.1.0);
  újabb BOM-nál ellenőrizni, változott-e a natív könyvtár NDK-bélyege.
- Frissítés után az új AAB-n újra megmérni: LOAD igazítás 0x4000, RELRO-vég,
  NDK-bélyeg, és a Play Console javaslat eltűnése a bizonyíték, nem a verziószám.

## 3. Natív hibakeresési szimbólumok hiánya — lezárva, nem kergetjük tovább

Kipróbálva: az 1.7.11-test572 (287600/287602) és az 1.7.12 (287700/287702)
buildben is bent volt a `debugSymbolLevel` beállítás, a Play Console
figyelmeztetése mindkét csomagnál megmaradt.

Ellenőrizve a 287700/287702 AAB-kon (2026-12-15 este): nincs
`BUNDLE-METADATA/com.android.tools.build.debugsymbols/` bejegyzés, és az egyetlen
natív kód függőségből jön — telefonon `libandroidx.graphics.path.so` +
`libdatastore_shared_counter.so`, Wearen csak `libandroidx.graphics.path.so`.
Mind stripped prebuilt, csak `.dynsym` van bennük, `.symtab`/debug szekció nincs,
így az AGP nem tud szimbólumot kinyerni belőlük. Saját natív kód nincs az appban.

Ez egyezik a hivatalos Android-dokumentációval: függőségek natív könyvtárai
jellemzően stripped állapotban érkeznek, ilyenkor a build „Unable to extract
native debug metadata … already been stripped” üzenetet ad
(https://developer.android.com/build/include-native-symbols).

Teendő: nincs. A figyelmeztetés nem blokkoló, csak az e két AndroidX-könyvtárban
történő natív összeomlások visszafejtését nehezíti. Újabb buildkört erre nem
érdemes fordítani; csak akkor változna, ha az AndroidX szimbólumokkal szállítaná
a könyvtárakat, vagy kikerülnének a függőségek közül.

## Összegzés

- Elavult API: AndroidX-belső, nincs teendő.
- 16 kB: ELF-igazítás már jó, régi NDK-bélyegű prebuiltek; határidő 2027-02-01;
  DataStore-frissítésnél 1.2.0 kihagyandó.
- Szimbólumok: lezárva — stripped AndroidX-prebuiltek, szimbólum nem nyerhető ki,
  figyelmeztetés marad, teendő nincs (287700/287702 AAB-n ellenőrizve).
- Egyik sem érinti a 2026-12-15-én beküldött éles hozzáférési kérelmet.
