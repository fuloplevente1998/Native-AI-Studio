# TrainPilot Native – munkarend-részletek (ritkán kellő szakaszok)

A [közös munkarend](AGENT_WORKFLOW.md) ritkán kellő szakaszai, tartalmi változtatás nélkül
kiszervezve (2026-12-21, két körben), hogy az induló olvasás rövidebb legyen. A fő fájl minden érintett
helyen ide hivatkozik; a szabályok hatálya nem változott.

## Opcionális fejlesztői eszközök

A feladathoz illő eszközt akkor használd, ha az adott platformon elérhető.
Az indítási sorrend, a platformprofil, az alagentek engedélyezése és a repo
ellenőrzési kapui az eszközök használatakor is érvényesek.

| Eszköz | Mikor használd |
| --- | --- |
| [SkillSpector (NVIDIA)](https://github.com/NVIDIA/SkillSpector) | Külső agent skill biztonsági átvizsgálásához, telepítés előtt. |
| [Ponytail](https://github.com/DietrichGebert/ponytail) | Implementáláskor a legegyszerűbb helyes megoldás és a meglévő komponensek újrahasználatának mérlegeléséhez. |
| [Context7](https://github.com/upstash/context7) | Külső könyvtár vagy API dokumentációjához, a Gradle-ban ténylegesen használt verzió alapján. |
| [Superpowers](https://github.com/obra/superpowers) | Összetett feladat tervezéséhez, módszeres hibakereséshez és ellenőrzéshez, a repo feladatbontási és CI-szabályai szerint. |
| [Context Mode](https://github.com/mksglu/context-mode) | Nagy Actions-napló vagy eszközkimenet célzott kereséséhez. A CI megállapításait továbbra is a pontos SHA-hoz tartozó eredeti bizonyíték alapján ellenőrizd. |

### Kötelező rövid feladatlap (sablon)

```text
Szerep és tényleges modell/effort:
Issue / felhasználói cél:
Elfogadási feltételek:
Forrás SHA, ág, worktree:
CODEMAP releváns bejegyzése:
Olvasandó dokumentumok / szerződésrészek:
Olvasható fájlok / diff:
Írható fájlok (read-only szerepnél: nincs):
Tiltott módosítások, megőrzendő viselkedés:
Célzott ellenőrzés és visszaadandó eredmény:
```


## Kiadási kivételek és közös CI-kör (a „Dizájn és ellenőrzés” szakaszból)

- Több elkészült javításnál a felhasználó közös main-integrációt és egyetlen
  közös CI-kört kér (2026-11-05). Az engedélyezett csomagban ne indíts minden
  ágra külön teljes futást; az automatikus PR-kör a javító commitban `[skip ci]`
  jelöléssel kihagyható, utána a teljes main-kapu kötelező. A workflow ellenőrzéseit
  ne gyengítsd. Félkész kód nem része a kész csomagnak; külön APK-kör nem kell.
- Jóváhagyott main APK/AAB kiadás blokkoló hibája esetén a felhasználó
  engedélyezi a célzott javítást közvetlenül mainen, külön PR és köztes
  teljes CI-kör nélkül. Ez kizárólag az adott kiadás bizonyított blokkolójára
  vonatkozik; új funkció, verzióemelés, tesztgyengítés, signer- vagy kapumódosítás
  nem tartozik bele. Először a hibás job logját és pontos source SHA-ját nézd.
  Átmeneti runner/infra/gyanús flaky hibánál kódváltoztatás nélkül elsőként a
  hibás jobot vagy failed jobs csoportot futtasd újra, függő kapukkal együtt.
  Azonos SHA sikeres shardjait és aláírt artifactjait a meglévő workflow
  szabályai szerint használd újra. GitHub rerun az eredeti SHA-t futtatja,
  ezért valódi kód- vagy tesztjavítás után új commit pontos SHA-ján kell
  ellenőrizni a változást; a régi futás zöld eredménye nem igazolja az új kódot.
  Az új SHA-ra egy közös kötelező main kapu, majd persistent signing; ne
  indíts felesleges külön PR CI-t, ne kerüld meg a teljes kaput.
  Aktív kiadás közben ne mozdítsd el szükségtelenül a main HEAD-et; külön
  dokumentációs merge ne veszélyeztesse a trusted-source ellenőrzést.

## Emulátoros vizuális ellenőrzés (opcionális)

- UI-, layout-, widget- és témaváltozásnál ajánld fel a GitHub Actions emulátoros
  előnézetet, hogy a felhasználó saját telefonjára telepítés nélkül ellenőrizhesse a
  tényleges megjelenést. A vizuális buildet a felhasználó indíthatja, vagy az agent
  az adott feladatra szóló egyértelmű felhasználói engedéllyel indíthatja és
  értékelheti. Nem kötelező minden commitra; egy célzott futás, a releváns
  méretek, témák és állapotok elegendők, ismétlés csak indokkal.
- A külön `trainpilot-visual-preview.yml` workflow (ha az adott forráson már
  elérhető és működése igazolt) izolált Android-emulátoron debug APK-t és
  instrumentációt használhat. A normál PR CI debug APK nélküli szerződését,
  a teljes JVM-kaput, a persistent signingot és a release-folyamatot nem
  helyettesíti vagy gyengíti. A helyi emulátor/Gradle telepítése továbbra sem cél.
- A képek valódi futó alkalmazásból vagy Android-renderelésből készüljenek,
  ne generált mockupból. A választott képernyő, widgetméret, téma, nyelv és
  állapot szerint rögzíts PNG-ket; tartsd meg a pontos forrás SHA-t,
  emulátor/API/méret metaadatot, teszteredményt és artifact/PNG hash-t.
  Adj át ellenőrizhető Actions/artifact-hivatkozást. A hiányzó vagy hibás
  képet ne jelentsd sikernek.
- A felhasználó vizuálisan elfogadhatja a változást a képek alapján.
  Ha az adott feladatra engedélyezte az agent-review-t, az agent ténylegesen
  nyissa meg és vizsgálja meg a képeket az elfogadási feltételek szerint:
  kontraszt, elférés, hierarchia, méret, fordítás és állapotok. A talált
  hibákat rögzítse, a javítást az engedélyezett hatókörben végezze, és szükség
  szerint új SHA-n ellenőrizze. Ne állítson vizuális ellenőrzést pusztán zöld CI
  vagy PNG-fájl létezése alapján. Alagent csak külön engedéllyel vonható be.
- Egy debug teszthostban renderelt RemoteViews nem valódi launcher-binding,
  a szintetikus fixture nem élő edzés vagy mérés. AOSP nem Samsung One UI;
  Wear, Health Connect, fizikai érintés/szinkron és teljes működés külön
  ellenőrzési állapot. Csak a ténylegesen támogatott felületeket és állapotokat
  jelentsd ellenőrzöttnek. Az agent vizuális review-ja nem jelent automatikus
  main-merge, kiadás vagy fizikai készülékes elfogadási engedélyt.
- Kizárólag izolált tesztadat és debug kulcs; valódi felhasználói adat, titok,
  release signer és külső feltöltés nincs. Részletes használat a
  `docs/VISUAL_PREVIEW.md` fájlban, amikor az integrált workflow rendelkezésre áll.

## Kiadás és lezárás

- A tényleges workflow és Gradle konfiguráció a mérvadó, ne hardcode-olj JDK/verziómintát szabályfájlba.
  A PR CI JDK 25 / Gradle 9.9.3 az auditált 2026-11-30-i állapotban; később mindig ellenőrizd.
- Jóváhagyott kiadási minta: zöld CI → jóváhagyott merge → signed APK+AAB (`build_aab=true`),
  mind a négy fájl verzió/signer/hash és nyers XML ellenőrzése. Play internal külön engedély.
  A Drive-csatoló korábbi bináris limitje miatt ne erőltesd az átadást; használj ellenőrzött artifact linket,
  vagy csak engedélyezett és ténylegesen támogatott feltöltést. Régi fájlok megőrzése.
- Play változásnapló: négy nyelv Play-címkékkel `<hu-HU>` `<de-DE>` `<en-US>` `<ro>`,
  nyelvenként ≤500 karakter, külön telefon és óra, az utolsó tényleges Play kiadás óta összes újítás.
- Páros verzióemelésnél a Play-szöveget is add hozzá a `docs/play-release-notes/<versionName>.md`
  fájlban, a [minta](PLAY_LISTING.md#github-releases--páros-build) szerint. Az ellenőrzött négyfájlos
  csomagot a GitHub Release workflow teszi elérhetővé. Az átadóban a GitHub Release linkje elegendő.
- PR-átadó: issue, ág, SHA, változás és indok, érintett fájlok, releváns regresszió,
  ellenőrzés előtte/utána (ha tényleges), első review-pont és nyitott kockázat.
  Végső jelentés: Módosítva / Teszt / GitHub / Következő lépés, tényleges modellkiosztás,
  kvóta csak ha látható, „MIT NEM ÉRINTETTEM ÉS MIÉRT”.
- HANDOFF: aktuális ág/PR/forrás, ellenőrzött állapot, nyitott munka, következő lépés,
  maximum 40–60 sor; régi lezárt állapot archívumba, nem törlendő. Múló státusz nem kerül
  AGENTS/CLAUDE/CODEX fájlba. Aktív külön PR-ek és függő készülékes ellenőrzések megmaradnak.
- Main merge, verzióemelés, kiadás, deploy, force push, adattörlés, új fizetős szolgáltatás,
  Drive-feltöltés, GitHub-komment és külső üzenet csak a rá vonatkozó engedéllyel.
  A fent dokumentált, szűk release-blokkoló kivétel megmarad. Háttérmunkát csak ténylegesen támogatott módban állíts.

### Alagent szerepek táblája

| Szerep | Hatókör és kimenet |
| --- | --- |
| Felderítő | Csak olvas: CODEMAP, szimbólumok, rövid fájl/sorlista, kockázat |
| Implementáló | Csak a kiosztott írható fájlok; minimális diff, regresszió, statikus ellenőrzés |
| Független reviewer | Csak olvas: követelmény, diff, releváns szerződés, tesztbizonyíték; hibák fájl/sor és súlyosság szerint |
| CI-ellenőrző | Csak olvas: job, SHA, nyers XML, artifact, hash, verzió, signer; nincs kód/teszt átírás |
| Főagent | Határok, engedély, kiosztás, integráció, diff, CI és átadás; közös fájlok egyetlen írója |

## Párhuzamos munka és feladathatárok

- Alagenteket csak felhasználói kérésre vagy az adott munkára szóló egyértelmű engedéllyel indíts. Párhuzamosítás előtt legyen
  issue-, ág- és teljes fájlszintű tulajdonos; ugyanazt a monolit fájlt két agent
  ne szerkessze egyszerre. Közös bekötést az integrátor végezze sorrendben.
- Egy `main` marad, rövid funkció-/dizájnágakkal. A címkék: `type:functional`,
  `type:design`, `type:data-ui`. [Részletes munkamenet](ISSUE_WORKFLOW_FUNCTION_DESIGN.md).
- Közös okot vizsgálni lehet együtt, de bizonyíték nélkül ne állíts közös okot.
  Példa: #128 stopper, #129 gyakorlatcsere, #130 kétszeri elvetés. #126 gombkontraszt
  ettől külön dizájnfeladat; egy színcsere nem javítja a kettős elvetést.
- A PR címéhez ne igazítsd utólag a követelményt: az issue elfogadási feltételeihez
  mérd az eredményt. Másik funkció fejlesztése miatt ne jelents egy jegyet megoldottnak.
