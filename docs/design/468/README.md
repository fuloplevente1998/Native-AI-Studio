# TrainPilot gyakorlatképek – #468

Fotórealisztikus állóképek a gyakorlatkönyvtár vizuális és szakmai felülvizsgálatához. Egy WebP egy gyári gyakorlat jellemző testhelyzetét mutatja. A fájlnév a natív katalógus stabil azonosítója.

A [manifest.json](manifest.json) az eredeti katalógussorrendben tartalmazza a magyar nevet, az eszközt, a kép elérési útját és SHA-256 lenyomatát. A forrás a `native-catalog-main-7473.json`, a main `2d8d9153` változatában. Az eredeti videókapcsolatok a katalógus `demo` mezőjében olvashatók.

A [képenkénti értékelés](VISUAL_REVIEW.md) tartalmazza a 15 képcsere eredményét és az öt további ellenőrzésre váró gyakorlatot.

## Offline mozgásbemutatók

A telefonos csomag 140 gyári azonosítóhoz tartalmaz saját, néma H.264-videót és WebP-posztert az `app/src/main/assets/exercise-videos/` alatt. A klipek 784×576 képpontosak és 24 képkocka/másodperc sebességűek. A manifest a fotó mellett rögzíti a klip és a poszter útvonalát, méretét és SHA-256 lenyomatát. A fájlok összesen 6 567 928 bájtot foglalnak. [Exercise Lab renderfutás](https://github.com/fuloplevente1998/TrainPilot-Exercise-Lab/actions/runs/47276213815)

## Képeredet és állapot

A képek ehhez a projekthez készültek az OpenAI képgenerátorával. Az egységes edző, ruházat és stúdió alapja a TrainPilot számára generált bicepszezős stílusreferencia. A képenkénti utasítást a gyári angol név, eszköz és végrehajtási leírás adta. Négymezős munkalapokból külön WebP készült minden azonosítóhoz.

A `generated_for_review` állapot a képfájl elkészültét jelzi. A fogás, a támaszpont, a mozgásváltozat, az eszköz geometriája és a testhelyzet edzői ellenőrzése szükséges az alkalmazásbeli felhasználáshoz. A tíz korábbi mozgásminta külön, stilizált 3D-videós pilot volt. A jelenlegi képek alkalmazásbeli bekötése és telefonos ellenőrzése későbbi munkaszakasz.

A T-rudas evezés (`t-bar-row`) külön képet kapott a hibás eszközelrendezésű első minta helyére. Az oldalnézet mutatja a sportoló mögötti padlórögzítést és az előtte lévő terhelt rúdvéget.

A vizuális átnézés után hét további gyakorlat önálló képet kapott.

- Az ülő lábhajlításnál mindkét lábszár a hengeren nyugszik a kezdőhelyzetben. Az egylábas változatnál az egyik sarok az ülés alá húzódik, a másik láb a talajon támaszkodik.
- Mindkét archúzás oldalnézete mutatja az edző előtt, arcmagasságban elhelyezett rögzítést és a húzás irányát.
- A gépi csípőtávolításnál a combok külső felülete a párnákhoz támaszkodik.
- A Pendlay-evezés a padlón nyugvó rúddal indul. A lábtolón végzett vádliemelésnél látszik az előláb támasza és a platform szélén túlnyúló sarok.
