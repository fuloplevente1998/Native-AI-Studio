# TrainPilot – aktuális átadás (2026-12-02)

**Indulás: [AGENTS.md](AGENTS.md)**. Innen minden modell a saját profilját és a közös munkarendet éri el.
Kódmunka: [CODEMAP](docs/CODEMAP.md) releváns része → célzott forrás/teszt. Ez a lap állapot, nem engedély.
Régi teljes átadó: [archív pillanatkép](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md).

## #468 Offline gyakorlatvideók – 2026-12-04

- A `codex/468-offline-exercise-videos` ág 140 ellenőrzött MP4-et és 140 posztert csomagol a gyári azonosítókhoz. A Videó gomb a lekerekített, témakövető lejátszót nyitja. A `kb-halo` hurokhatárán a renderellenőrzés kis képi ugrást jelzett.
- Fizikai átnézéshez a vizuális preview workflow `exercise_video_test_apk` kapcsolója ad külön telepíthető `com.TrainPilot.com.preview` APK-t. Az emulátorteszt repülő módban két témán ellenőrzi a lejátszást, a teljes képernyőt és a bezárást. A készülékes elfogadást a felhasználó végzi.
- A `feat/468-video-sources` előkészítő ág a #492 draft PR-ra épül. Az ülő csigás evezés és az egylábas román felhúzás ellenőrzött új MP4-je és posztere a stabil katalógus-ID szerinti helyre került. A manifest klipenként rögzíti a forráscommitot, a futást és a lenyomatokat. A helyi ellenőrzésben mind a 280 csomagolt médiafájl egyezett a manifesttel. [Ellenőrzött render](https://github.com/fuloplevente1998/TrainPilot-Exercise-Lab/actions/runs/47472183479)
- A #495 draftban a fordított evezés 16 mintás klipje és posztere is cserélődött. A YouTube-gomb a korábbi katalóguslinket használja, és a másik TrainPilot-repó lejátszását követő meglévő WebView-t nyitja ugyanabban a párbeszédablakban. A szűk sorokban a forrásváltás az ablakból érhető el. A hat keresőlinkhez nincs beágyazott videógomb. [Fordított evezés render](https://github.com/fuloplevente1998/TrainPilot-Exercise-Lab/actions/runs/47499144954)

## Izomtérkép párbeszédablak és segédizmok

- [#491](https://github.com/fuloplevente1998/Native-AI-Studio/pull/491), `fix/library-muscle-dialog` a `0e1d8e1e` mainről. A fő kategóriák közvetlenül szűrnek. Az Izomtérkép külön párbeszédablakban nyílik, választás után bezárul. A kiválasztott izom a vízszintes szűrősáv elején aktív, az Izomtérkép gomb megtartja a feliratát.
- A könyvtár a meglévő katalógus elsődleges és segédizom-kulcsait használja. A segédizmok saját sort kapnak, a címlista és a rendes edzésindítás megmarad. A felszerelés menü a már meglévő témás popup és kijelölés festékét használja.
- A vádli szűrhető, és a térdnél vágott fotó helyett a meglévő teljes alakos sematikus ábrán jelenik meg. Normál és Liquid Compose-regresszió. Fizikai vizuális ellenőrzés és kiadás külön.

## Izomrész szerinti gyakorlatválasztó · 1.5.14 / 2832

- `feat/exercise-muscle-regions` a `801e6886` mainről. A jóváhagyott mockup alapján a lista fölé nyílik az izomválasztó, választás után összecsukódik, és a vízszintes sávban marad az izomrész. A felszerelés szűrő együtt működik vele.
- A mell, váll, hát és láb pilot régiói stabil katalógus-ID-khez és külön anatómiai maszkokhoz kötöttek. A besorolás a könyvtár szűréséhez tartozik, a napló és az izomterhelés számítása érintetlen. Normál és Liquid Compose-regresszió.
- Jóváhagyott kiadási kódok: telefon 283200, Wear 283202. Draft PR, teljes CI, main, aláírás és a GitHub Release státuszát a PR átadója rögzíti. Fizikai megjelenés külön ellenőrzendő.

## GitHub Releases – páros build

- A `ci/github-signed-releases` ág a sikeres main aláírási futás négy ellenőrzött fájlját publikálja. A kiadási leírás két platform és négy nyelv szerint készül a [Play-mintából](docs/PLAY_LISTING.md#github-releases--páros-build).
- Az első csomag az 1.5.12 / 2830 meglévő, sikeres [46667433256-os buildje](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46667433256). A publikáló workflow a futás azonosítójával indítható.

## Páros build – 1.5.13 / 2831 (2026-12-02)

- A felhasználó új, emelt verziójú buildet kért a `1dd148f6` main forrásból. Telefon 283100, Wear 283102.
- A [Play-leírás](docs/play-release-notes/1.5.13.md) az 1.5.11 óta biztosan új, felhasználói változásokat foglalja össze. A teljes main CI és a külön aláírási kapu a buildet ellenőrzi.

## Páros build – 1.5.12 / 2830 (2026-12-01)

- Felhasználói jóváhagyással a telefon és Wear külső verziója 1.5.12, a belső kód 283000 és 283002. Alap: a #483-at tartalmazó main `9b93e630`.
- A verzióforrás a két Gradle-fájl. Átadási kapu: az új main SHA teljes CI-je és automatikus persistent signing, nyers XML, telefon/Wear APK+AAB metaadat, signer és SHA-256 ellenőrzés.
- Az előző 1.5.11-es main CI zöld volt. Az ahhoz tartozó aláírási körben a `UnifiedHealthJournalUiRegressionTest` időtúllépése megállította az átadást.

## Gyakorlatfotók, külső edzések és agent eszközök – 2026-12-01

- [#483](https://github.com/fuloplevente1998/Native-AI-Studio/pull/483) a jóváhagyott közös csomag (#471, #480, #482). A részletes nézet a gyári ID alapján tölti be a kis Mozdulatminta képet. Saját vagy kép nélküli gyakorlatnál a metaadatok önállóan jelennek meg.
- A #480 listáján elérhető alkalmazásnév látszik, az import az eredeti forrásazonosítót használja. Az öt [opcionális fejlesztői eszköz](docs/AGENT_WORKFLOW.md#opcionális-fejlesztői-eszközök) a közös munkarendben szerepel.
- Ellenőrzés: 140 WebP azonosító, SHA-256 és dekódolás, célzott regressziós esetek és a #483 saját CI-je. [#468](https://github.com/fuloplevente1998/Native-AI-Studio/issues/468) és [#481](https://github.com/fuloplevente1998/Native-AI-Studio/pull/481) az illusztrációk és animációk folytatásához nyitva marad.

## Jóváhagyott közös integráció – #476 / #478 / #479 (2026-11-30)

- [#476](https://github.com/fuloplevente1998/Native-AI-Studio/pull/476): magas és adaptív widget, palettafüggő CTA, olvasható ikon/stopper; változatlan natív állapot és megnyitás. A két hibás elférési teszt javítása után zöld [CI 46489467750](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46489467750), HEAD `37e771fc0272299670b459b505ca40297f5bf0fb`.
- [#478](https://github.com/fuloplevente1998/Native-AI-Studio/pull/478): opcionális emulátoros vizuális workflow; javított instrumentációs BuildConfig és AVD-regiszter. HEAD `229df9f3e5475fc83b7c636398d775252822219e`, zöld [regresszió 46502689236](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46502689236) és [emulátor 46502689256](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46502689256); artifact 15418607550, 15 PNG, manifest, tesztlog; SHA-256 `d78fafcd9de9ecee8c639dddf295ac044d75be23310ecc9c3a65034c51241c5a`. Fixture nem élő edzés, debug host nem launcher. [Használat](docs/VISUAL_PREVIEW.md).
- [#479](https://github.com/fuloplevente1998/Native-AI-Studio/pull/479): opcionális felhasználói vizuális elfogadás, külön engedélyhez kötött agent-review a közös munkarendben. #478 és #479 az integrációs `design/475-widget` ágba merge-elve, közös állapot `fcfc84bb42c1c0a79bcf4bc8878361748a258447`.
- A felhasználó jóváhagyta a három PR közös main merge-ét és egy közös teljes main CI-kört. A végleges main SHA és eredmény külön ellenőrzendő; korábbi zöld futások nem az új main SHA bizonyítékai. Verzióemelés/Play/Drive nincs újonnan engedélyezve.
- Fizikai Samsung launcher és valódi live edzés integráció továbbra is függő. #471 (140 fotórealisztikus gyakorlatkép) változatlanul nyitott draft; felhasználói kérésre holnapra marad.

## Main – 1.5.11 / 2829, jóváhagyott páros verziófrissítés

- A felhasználó jóváhagyta a #473 main merge-et, majd a widget újdonsága miatt mindkét verzió frissítését
  a main buildből: 1.5.11, telefon 282900 / Wear 282902, a meglévő release-séma szerint.
- [#473](https://github.com/fuloplevente1998/Native-AI-Studio/pull/473) merged:
  `ef247b6e6ab23c13ae49259523bc7069b76eefe0`. A PR CI [46465514714](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46465514714)
  7/7 sikeres a `9fc3047` headen; [main CI 46466760873](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46466760873)
  sikeres a merge SHA-n, 1.5.10 forráson. Az ehhez tartozó [signing 46467763614](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/46467763614)
  a verziófrissítés előtti állapot, nem 1.5.11 bizonyíték.
- Widget: launcher méret, mentett paletta, edzés/pihenő a meglévő natív állapotból,
  Chronometer, edzés nélkül Edzés fül; natív állapot- és RemoteViews-regresszió.
- #474: opak palettafüggő alap a térkép fejléc/mérőszám/vezérlő és GPS-hiba körül;
  közös Liquid térképstílus-választó, körvonalas GPS indítógomb; célzott regresszió.
- Egységes agent belépés, közös workflow, külön profilok, rövid HANDOFF és célzott CODEMAP mainen.
- Új verzióforrás: csak a két Gradle-verzió és ez az átadó változik; alkalmazáslogika, signer és workflow változatlan.
  Következő: a 2829-es main SHA teljes CI-je és automatikus persistent signing, telefon/Wear APK+AAB pár,
  nyers XML, verzió, signer, hash ellenőrzése. Play-feltöltés nincs engedélyezve.
- Fizikai Samsung launcher méretezés, témafrissítés, háttérből megnyitás, pihenő/szünet és valódi Maps
  sötét/világos stílus, aktív/kész állapot, érintések függők; zöld CI nem fizikai elfogadás.

## Előző kiadás – 1.5.10 / 2828

- #470: `1fe05a398223cba8544ee333132b75ea74de911a`, telefon 282800 / Wear 282802.
  #466 nyolc kontrasztos paletta; #467 külső import ikon a Naplóban.
- Magyar Play változásnapló: Megújult mind a nyolc kontrasztos téma, jobban elkülönülő felületekkel.
  A Naplóban külön ikon jelzi a külső forrásból importált edzéseket.
- #468/#471 nem része a 2828 csomagnak; külön munkát ne oszd ki újra, az aktuális PR-listát nézd.
- Korábbi bizonyítékok, verziók, release-korlátok és nyitott készülékes ellenőrzések:
  [archív átadó](docs/archive/HANDOFF_2026-11-30_PRE_AGENT_WORKFLOW.md), csak releváns szakasz keresésével.
