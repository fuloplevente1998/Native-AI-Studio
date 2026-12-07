# TrainPilot – aktuális átadás (2026-12-08)

**Indulás: [AGENTS.md](AGENTS.md)**. Kódmunkához az érintett [CODEMAP](docs/CODEMAP.md) szakasz az első lépés.
A korábbi kiadások és nyitott készülékes ellenőrzések: [előző átadó](docs/archive/HANDOFF_2026-12-05_PRE_1.6.0.md).

## #493 – helytájékoztatás és 1.6.3 kiadási forrás (PR #508)

- A PR telefonon `1.6.3` / `283800`, Wear OS-en `1.6.3` / `283802` verziópárt állít be; a `2838` kiadási előtag és a `00`/`02` páros suffix megmarad.
- A négy nyelvű telefonos és Wear „Újdonságok” a felhasználó által közölt `1.6.1` / `283600` / `283602` Console-kiindulótól lefedi a mainen igazolt #503–#506 felhasználói változásokat, a #507 összegzést és a #508 GPS-tájékoztatást. A blokkok határa 500 karakter.
- [PR #508](https://github.com/fuloplevente1998/Native-AI-Studio/pull/508) régi CI futása `7a6afff` SHA-n egy `FirstRunPlannerRegressionTest` Compose timeout miatt bukott; az aktuális verziómódosítás utáni CI szükséges. Ha ugyanaz az izolált timeout ismétlődik, csak az érintett job futtatható újra.
- Sikeres friss PR-ellenőrzések és tartalmi validálás után a PR mainre kerülhet a felhasználó engedélyével; utána a main pipeline készíti az egyesített, aláírt párost. A régi 47939582243 aláírási futást ne indítsd újra. A Play Console élő állapota nincs ellenőrizve, ott nem történt publikálás.

## Készülékes Google és Wear javítások

- A csomag verziója 1.6.2, telefonon `283700`, Wear OS-en `283702`. [Négy nyelvű Play leírás](docs/play-release-notes/1.6.2.md)
- A [#506](https://github.com/fuloplevente1998/Native-AI-Studio/pull/506) javítja az ismétlődő Telefon műveletet, a megnyitás előtti edzésközzétételt, az órás visszaigazolás kezelését és az átmeneti Google-engedélyhibát. [Hibapontok](docs/FIXES_2836.md)
- A futó edzésben a gyakorlat cseréje megtartja a listahelyet, az eltávolítás a gyakorlatválasztóban érhető el. A korábbi sorozatok a tartós edzésadatban és a naplóban követhetők.
- Az izomtérkép külön Has szűrőt ad a Törzs csoport mellett. A gyakorlatlista, a részletes izomtérkép és az edzés feliratai a konkrét célizmot követik.
- A stopperes szerkesztő a natív sorozatlistát mutatja. A plusz új sorozatot hoz létre, a rögzített idő módosítható, az eltávolítás megerősítést kér. A lenyitott intervallumbeállítás az app közös vezérlőit használja.
- Az edzésösszegzés közös statisztikasávot, kompakt visszajelzéssorokat és rögzített naplómentést kapott. A gyakorlatválaszok külön panelen menthetők. [Jóváhagyott mockup](https://github.com/fuloplevente1998/Native-AI-Studio/issues/507)
- Fizikai ellenőrzéshez a telefon és az óra párosított buildje kell. Külön próba az első Google-engedélyezés, a telefon vezérlésével és az órás méréssel futó edzés, valamint a Beállításokból és az Edzés oldalról indított tulajdonosváltás.

## Liquid Arany, Napló, Edzés és Naptár

- A [#505](https://github.com/fuloplevente1998/Native-AI-Studio/pull/505) csomagban az Arany téma réz–málna színeket kapott. A mentett témakulcs azonos. A Wear paletta az új színekhez igazodik.
- A Napló menüikonja témaszínű, a szerkesztő törlőikonja kisebb, a Teljesítve állapot a sor jobb oldalán van.
- Liquid nézetben a következő edzés felül jelenik meg, a további napok kompakt sorokban indíthatók. A havi naptár az utolsó hétig ér, a tervezősáv közvetlenül utána jön.
- A fizikai készülékes ellenőrzés témái a paletta, a naplósorok kontrasztja és a rövidebb hónapok elrendezése.

## Liquid felületfinomítások a main ágon

- A [#503](https://github.com/fuloplevente1998/Native-AI-Studio/pull/503) egységesíti a plusz és a bezárás látható méretét. Erősebb kijelölést ad az izom- és felszerelésszűrőnek, és az Új gyakorlat űrlap közös Liquid felületeket használ.
- A [#504](https://github.com/fuloplevente1998/Native-AI-Studio/pull/504) lapozható fotónaplót, közös videóforrás-választót, rögzített egészségügyi fejléceket és pontos naptárelőnézetet ad. A két PR közös main regresszióban fut.
- A készülékes ellenőrzés témái a kis kijelzős Liquid nézet, a fotógesztus és a tényleges videólejátszás.

## 1.6.1 / 2836 – kompakt gyakorlatválasztó

- A jóváhagyott B elrendezés a Gyakorlatkönyvtárban és a Gyors edzés Ismétléses és Időzített fülén. A Gyors edzés mindhárom módja a fejlécben marad, keskeny nézetben az ikon a felirat fölé kerül.
- Az izomszűrés az Izomtérképben érhető el, a Kar és az Összes izom is itt választható. Az aktív izom a gomb feliratában jelenik meg. A csillag a kedvenceket, a személyikon a saját gyakorlatokat szűri, a plusz új gyakorlatot indít.
- Telefon `283600`, Wear `283602`. [Kiadási szöveg négy nyelven](docs/play-release-notes/1.6.1.md). A teljes regresszió a megszokott GitHub Actions folyamatban fut.

## 1.6.0 / 2835 – teljes alakos izomterhelés

- A [#501](https://github.com/fuloplevente1998/Native-AI-Studio/pull/501) új belső kódja telefonon `283500`, Wearen `283502`. A megjelenített verzió `1.6.0`.
- A módosítás újrahasználja a könyvtár teljes alakos atlaszát a Fejlődés, a naplózott edzés és a gyakorlatrészletek közös terhelési ábráján, a nagyított nézetben is.
- A korábbi maszkok az atlasz felső részéhez illeszkednek. A külön rögzített vádliadat saját maszkot kap. A kijelölés, nagyítás és a gyakorlatsorok megnyitása a meglévő műveleteket használja.

## 1.6.0 / 2834 – izomtérkép és YouTube

- A [#499](https://github.com/fuloplevente1998/Native-AI-Studio/pull/499) és [#498](https://github.com/fuloplevente1998/Native-AI-Studio/pull/498) közös integrációja. Telefon `283400`, Wear `283402`, a megjelenített verzió `1.6.0`.
- A két javítás forrását tartalmazó [optimalizált teszt-APK](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/47556895728) mérete 16,97 MB. A tesztcsomagolás külön ágon van.
- A main CI és a megszokott aláírási folyamat a 2834-es forrást ellenőrzi. Az Arnold-nyomás online lejátszását fizikai eszközön lehet igazolni.

## Izomtérkép – teljes alak és vádli

- `fix/full-body-muscle-map` a `8412c68f` mainről. A könyvtár eredeti elöl- és hátulnézeti anatómiai képéhez térdtől lefelé illesztett rajz készült. A vádli választása ugyanazt a teljes alakos képet használja, a hátulsó vádlik saját maszkkal emelkednek ki.
- A többi izom meglévő rétege az eredeti kép koordinátáin marad. A 3 oszlopos választó megmarad. A normál és Liquid regresszió ellenőrzi a vádli kijelölését, a standard témában a vádli és a mell képpontjának változását is.

## YouTube – fekete lejátszó az Arnold-nyomásnál

- `fix/exercise-youtube-black` a `8412c68f` mainről. Az eredeti Arnold-nyomás katalógus-ID és YouTube-link megmarad. A WebView helyi HTML-t tölt be az alkalmazás HTTPS alapcímével a YouTube dokumentált referrer-kezelése szerint.
- Az elakadt betöltés vagy indítás 18 másodperc után hibát jelez. Újrapróbálkozás, belső böngésző és külső YouTube-megnyitás érhető el. A [#59 készülékes visszajelzése](https://github.com/fuloplevente1998/Native-AI-Studio/issues/59) szerint az appon belüli normál YouTube-oldal lejátszható volt a régi fekete iframe mellett. Az offline kliphez a Videó gombbal vissza lehet váltani.
- JVM regresszió az Arnold-linkre és az időtúllépésre, Node a lejátszó eseményeire, az emulátorteszt repülő módban a hibajelzésre. A tényleges online lejátszás telefonon ellenőrzendő.
- A visszateszten a betöltésjelzés eltűnt, de a kép fekete maradt. A #498 ellenőrzi a készen álló beágyazás két képmintáját, és a belső böngésző gomb kész állapotban is elérhető. A mintát helyben feldolgozza és eldobja.

## Izomtérkép – helyben látható kijelölés

- `fix/exercise-muscle-map-preview` a `47188576` mainről. Koppintáskor az izom kiemelése az ablakban változik. Bezárás után a könyvtár aktív szűrője továbbra is látható.
- A kompakt rács fölött rögzített testkép marad. Keskeny kijelzőn vagy nagy betűméretnél két oszlop és görgethető lista van. Az öt szürkeárnyalatos fő izommaszk a Fejlődés nézet közös színezését használja.
- A normál és Liquid Compose-regresszió ellenőrzi a nyitva maradó választót, a látható előnézetet és a szűrőt. A mell maszkjánál a regresszió külön összeveti a színezett és az érintetlen képpontot.

## 1.6.0 / 2833 – közös integráció

- A `release/1.6.0` ág alapja `0e1d8e1e`. Gyakorlatkönyvtár [#491](https://github.com/fuloplevente1998/Native-AI-Studio/pull/491) `5abadaf0`, offline lejátszó [#492](https://github.com/fuloplevente1998/Native-AI-Studio/pull/492) `449bbd84`, videócsere és YouTube [#495](https://github.com/fuloplevente1998/Native-AI-Studio/pull/495) `48f55f9d`.
- A telefon 140 offline klipet és posztert csomagol. Frissült az ülő csigás evezés, az egylábas román felhúzás és a fordított evezés klipje. A YouTube-gomb a korábban társított konkrét videót ugyanabban az ablakban nyitja. Szűk soroknál a forrásválasztás a lejátszóban érhető el. A hat keresőlinkhez nincs beágyazott videógomb.
- A fő izomcsoportok közvetlenül szűrnek. Az Izomtérkép külön ablak, választás után az aktív izom a vízszintes sávba kerül. A segédizmok saját sort kapnak, a felszerelés menü témakövető.
- Telefon `283300`, Wear `283302`, mindkettő `1.6.0`. [Kiadási szöveg négy nyelven](docs/play-release-notes/1.6.0.md).
- A #491 és #495 saját teljes CI-je sikeres. A [videós emulátorfutás](https://github.com/fuloplevente1998/Native-AI-Studio/actions/runs/47514397859) normál és Liquid témán ellenőrizte a lejátszót. A main teljes CI-je után az automatikus aláírás és a GitHub Release adja át a négy csomagot.
- Fizikai vizuális ellenőrzés függő. A `kb-halo` következő renderjavítása a [külön Exercise Lab PR-ban](https://github.com/fuloplevente1998/TrainPilot-Exercise-Lab/pull/2) folyik. Az előző, csomagolt halo klip van az alkalmazásban.
