# TrainPilot Native – közös agent munkarend

Kanonikus végrehajtási és delegálási szabályok minden modell számára. Belépés: [AGENTS.md](../AGENTS.md).
A főagent saját platformprofilja ([CODEX](../CODEX.md) vagy [CLAUDE](../CLAUDE.md)) csak modellt és
eszközspecifikus szabályt határoz meg; a közös adat-, CI-, release- és jogosultsági kapukat nem írja felül.
Az aktuális állapot a [HANDOFF](../HANDOFF.md), történet az [archive](archive/).

## Feladattípusonkénti olvasás

Az AGENTS.md indulási sorrendje után, csak a releváns szakaszokat olvasd. A cél és az elfogadási feltételek
a tényleges issue-ból vagy a felhasználói kérésből származnak; ha nincs issue, ne találj ki egyet.

| Munka | Kötelező releváns dokumentum / forrás | Cél |
| --- | --- | --- |
| Funkcióhiba, új funkció | [Issue workflow](ISSUE_WORKFLOW_FUNCTION_DESIGN.md), [constitution](../.specify/memory/constitution.md), CODEMAP | Reprodukció, ok javítása, elfogadási regresszió |
| UI / layout / kontraszt | [FRAME_DESIGN_SYSTEM](FRAME_DESIGN_SYSTEM.md), CODEMAP | Jóváhagyott mockup, közös komponens, olvashatóság és 48 dp érintés |
| Emulátoros vizuális ellenőrzés | A `trainpilot-visual-preview.yml` workflow és a `docs/VISUAL_PREVIEW.md` leírás, ha az adott ágon elérhetők | Valódi renderelt képek, felhasználói vagy engedélyezett agent-review, telepítés nélkül |
| Liquid Glass / saját téma | [KYANT_GLASS_PLAN](KYANT_GLASS_PLAN.md), [LIQUID_GLASS_THEMES](LIQUID_GLASS_THEMES.md), szükség szerint [CUSTOM_THEME_EDITOR_350](CUSTOM_THEME_EDITOR_350.md) | Egy anyagrendszer; kontraszt, fallback és teljesítmény |
| GPS / mérés / aktív edzés | constitution, CODEMAP mérési/ownership része | Valós mérés, explicit művelet, időzítő, adatmegőrzés |
| Phone–Wear / Health | constitution, shared szerződések, releváns [WEAR_367_CONTROL_INTEGRATION](WEAR_367_CONTROL_INTEGRATION.md), [WEAR_AUTO_MEASUREMENT_351](WEAR_AUTO_MEASUREMENT_351.md), [WORKOUT_HEALTH_2814](WORKOUT_HEALTH_2814.md) | Egy motor, ACK, forráshelyes mérés, deduplikáció |
| Adatbázis / backup / restore | constitution, CODEMAP tároló/migráció/backup része | Tranzakció, adatmegőrzés, privacy, restore-fence |
| Refaktor | [REFACTOR_PLAN](REFACTOR_PLAN.md), CODEMAP | Tiszta mozgatás, ellenőrizhető egyenértékűség |
| CI / build | Tényleges [CI workflow](../.github/workflows/trainpilot-android-ci.yml), hibás job logja, szükség szerint [CI_PARALLELIZATION](CI_PARALLELIZATION.md), [BUILD_MODERNIZATION](BUILD_MODERNIZATION.md) | Pontos SHA, nyers XML, valódi hiba és meglévő kapu |
| APK/AAB / signing | Tényleges [signing workflow](../.github/workflows/trainpilot-persistent-signing.yml), app/Wear Gradle és aktuális verzióforrás, [ANDROID_KEYS_SETUP](ANDROID_KEYS_SETUP.md) csak szükség szerint | Páros verzió, signer, hash, release-bizonyíték |
| Play | [PLAY_LISTING](PLAY_LISTING.md), [PLAY_HEALTH_DECLARATIONS](PLAY_HEALTH_DECLARATIONS_2026-11-13.md), tényleges kiadási workflow | Tényszerű lokalizált kiadási információ, külön engedély |
| Docs / státusz / review | Csak érintett dokumentum, issue, diff, vagy log; CODEMAP ha kódot érint | Aktualizálás, hivatkozás, bizonyíték; nem implementáció |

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

## Főagent – végrehajtás és feladatbontás

- Feladat, issue és elfogadási feltételek alapján rövid terv: cél, határok, függőségek, kockázat,
  saját ág/worktree, fájltulajdonos, ellenőrzés és – ha kért – agentkiosztás. Csak hiányzó lényeges adatot
  kérdezz (legfeljebb négy kérdés), ismert követelményt ne kérdezz újra.
- A nagyobb feladat kis, ellenőrizhető egységekre bontható; függőségek és nagy kockázatok először.
  A főagent integrátor: a közös fájlok módosítását sorrendben végzi, és a követelményekhez mér minden diffet.
- Egyszerű feladatot a főagent önállóan elvégezhet. Alagent csak felhasználói kérésre vagy az adott munkára
  szóló egyértelmű engedéllyel, valóban hasznos elkülöníthető feladatra. Nincs kötelező agentgyártás.
- Verziósorrend: a Play-ba menő build kapja az új `X.Y.Z` verziónevet (belső kód a következő sorszám). Közbülső tesztbuild: `X.Y.Z-test<PR>` vagy `-rc<N>` a következő Play-verzió előtt, a jegyzet az alap `X.Y.Z.md`; a kiadás prerelease, nem „latest”.
- Visszajelzéseket gyűjtő draft PR-ba rögzítjük (`docs/FIXES_<verzió>.md` táblázat); kódolás csak
  „mehet” után, egy közös CI-körrel. UI-változás előtt mockup, kódolás a jóváhagyása után.
- Ne olvasd újra a változatlan nagy fájlokat, generált outputot, lockfile-t, archívumot; módosult vagy
  integrációhoz szükséges forrást viszont ellenőrizz újra. Keresés: `rg`, fájllista: `rg --files`.
  Az archívumot a .ignore miatt szükség esetén célzott `rg -uu` kereséssel használd.
- Elakadáskor pontos akadály, csak független engedélyezett részfeladattal folytass; ne kerülj meg kaput.
  Külön kezeld a megvalósítást, automatizált tesztet, buildet, fizikai elfogadást és release-t.
- A stabil szabályokat ne módosítsd munkamenetenként cache-optimalizálás címén; hosszabb munka közben
  érdemi státuszjelzés. Felhasználói megállítás vagy valós limit esetén őrizd meg a munkát és a folytatási pontot.

## Alagent protokoll (minden modell)

| Szerep | Hatókör és kimenet |
| --- | --- |
| Felderítő | Csak olvas: CODEMAP, szimbólumok, rövid fájl/sorlista, kockázat |
| Implementáló | Csak a kiosztott írható fájlok; minimális diff, regresszió, statikus ellenőrzés |
| Független reviewer | Csak olvas: követelmény, diff, releváns szerződés, tesztbizonyíték; hibák fájl/sor és súlyosság szerint |
| CI-ellenőrző | Csak olvas: job, SHA, nyers XML, artifact, hash, verzió, signer; nincs kód/teszt átírás |
| Főagent | Határok, engedély, kiosztás, integráció, diff, CI és átadás; közös fájlok egyetlen írója |

Egy fájlnak egyszerre egy írója van. Alagent nem delegál tovább, nem merge-el, nem emel verziót,
nem indít külön CI-t, nem kommentel és nem változtat globális szabályt. Hatókörön kívüli függőség esetén
jelzés a főagentnek; ne módosítsd önállóan. A reviewer friss, független kontextussal csak hibát jelez;
a javítást a kijelölt implementáló vagy integrátor végzi. Claude egyidejűleg egy alagentet használ;
más platformon párhuzamos olvasás/írás csak kifejezett engedéllyel és elkülönített tulajdonossal.
Sorrend, ha releváns: felderítés → implementáció → független review → integráció/javítás → közös CI → bizonyítékellenőrzés.

### Kötelező rövid feladatlap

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

Alagent csak a feladatlap és releváns dokumentumrészek alapján indul, a teljes HANDOFF és archívum nélkül.
A visszaadott eredmény: fájl/sor, változás vagy megállapítás, bizonyíték, mi nem ellenőrzött, következő lépés.
A főagent rögzíti a ténylegesen igazolható modellkiosztást (nem feltételezett API-nevet).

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

## Natív architektúra és adatbiztonság

- Ez a `fuloplevente1998/Native-AI-Studio` natív Kotlin/Compose repó: telefon `app`,
  óra `wear`, közös szerződések `shared`. Az eredeti
  [TrainPilot](https://github.com/fuloplevente1998/TrainPilot) viselkedési referencia;
  annak WebView/Capacitor forrását és buildkapuit ne másold át automatikusan.
- Őrizd meg az egyetlen natív motort, Room/DataStore-t, stabil workout/set ID-ket,
  egy időzítő-tulajdonost, ownership/epoch/ACK, explicit resume, finalization/discard,
  receipt, tombstone és restore/replacement generation védelmeket. Ne reseteld az
  adatokat vagy recovery állapotot hibaelfedéshez. Tartós művelet előtt nincs siker-nyugta.
- Napló, futó session és helyreállítható draft külön felelősség. Ismételt mentés
  ugyanazzal az ID-val nem hozhat létre dupla edzést; késői callback nem támaszthat
  fel elvetett/törölt sessiont. Ne vezess be párhuzamos Studio-motort.
- Valós mérés, pontos időablak és forráseredet kell. Hiányzó adat nem nulla;
  tükrözött Samsung/Health Connect/Wear mérés egyszer számít. Aktív és összes kcal
  nem adható össze. Ne gyárts Coach-javaslatot vagy mérési adatot.
- GPS/fotó privát tár és alapból kikapcsolt health backup-consent megmarad.
  Package `com.TrainPilot.com`, tartós signer és meglévő migrációk megőrzendők.
  Titkot ne kérj/naplózz/commitolj; verziót ne emelj automatikusan.
- A részletes, meglévő szerződések: [constitution](../.specify/memory/constitution.md).

## Forrásstruktúra és fájlméret

- Az élő telefon UI a `com.example` fa (`TrainPilotAppRoot`); a `com.repforge.app` a motor,
  tárolók, ViewModelek. Wear: `com.repforge.app.wear`, shared: `com.repforge`.
- Cél ≤600 sor; új fájl >900 sor tilos (`SourceSizeGuardTest`); tiszta áthelyezéshez
  `scripts/verify_move.py`, [REFACTOR_PLAN](REFACTOR_PLAN.md). Shared szerződés változásakor
  mindkét app érintett; páros verzióemelés csak külön engedéllyel.
- Új/mozgatott/átnevezett fájl vagy megváltozott funkció–teszt leképezés → CODEMAP frissítése ugyanabban a PR-ban.
- UI: kompakt, témakövető paletta, íves keret, 48 dp érintés; alulról nyíló lapok
  (`TrainPilotSheetRoutes`, `TrainPilotRouteSheet`) a tartalom magasságáig.

## Dizájn és ellenőrzés

- A meglévő palettát és komponenseket használd: `TrainPilotFrames`,
  `TrainPilotOutlinedButton`, egy hangsúlyos külső keret, finomabb belső panelek.
  [Kerethierarchia](FRAME_DESIGN_SYSTEM.md). A piros X jelentése, kompakt
  elrendezés, nagy betűméret, fordítás és érinthetőség maradjon használható.
- A hibát javítsd először; regressziót ne fedj el tesztgyengítéssel vagy tiltással.
  Funkcióhibánál a hibás viselkedést kiváltó esetet védd; a puszta UI-node létezése
  nem bizonyítja a gomb működését. Egyszerű, visszafordítható ikoncseréhez ne írj
  önmagát ellenőrző tesztet. Elavult tesztet csak indokkal távolíts el.
- Teljes Android/Gradle/JVM teszt és APK-fordítás a meglévő **GitHub Actionsben**:
  `trainpilot-android-ci.yml`, illetve `trainpilot-persistent-signing.yml`.
  Helyben feltárás, szerkesztés, diff/szintaxis és indokolt gyors ellenőrzés.
  Ne telepíts helyi Gradle/emulátor környezetet, ne hozz létre kerülő buildkaput.
- PR CI: teljes JVM regresszió, debug APK-csomagolás nélkül. Átadandó telepítő:
  telefon **release**, Wear **R8 + resource shrinking release**, azonos signed runból.
  Ne futtasd újra a teljes kaput minden apró lépésre; a meglévő cache maradjon meg.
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
- Pontos source SHA és nyers XML alapján jelents: tesztszám, failure/error/skipped.
  A letöltött artifact digestjét ellenőrizd. APK-nál package/verzió/hash/tartós signer
  és phone/Wear páros ellenőrzés kell. Teljes aláírt URL-t vagy hosszú logot ne írj ki.
- Implementáció, CI, APK-átadás és fizikai Samsung/HC/Wear/vizuális elfogadás
  külön állapot. A zöld fixture nem készülékes bizonyíték. Külön engedély esetén a kért APK-k az ismert
  TrainPilot Native Drive-mappába kerülnek, régi fájlok megőrzésével és metaadat-visszaolvasással.
- Átadáskor frissítsd a rövid handoffot: ág/commit/PR, konkrét változás,
  ellenőrzés, korlát és következő lépés. Múló státuszt ne halmozz ebbe a szabályfájlba.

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
