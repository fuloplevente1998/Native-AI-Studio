# TrainPilot 1.9.0 – fekvő nézet, tizenkettedik készülékpróba

Kiindulás a lezárt 1.8.4 kiadás (`cf1ae97e`). A 36 látványterv a vizuális irányt adja. A megvalósítás a meglévő Compose-komponenseket, eseményeket, nyelvi szövegeket és palettákat használja. Az 1.9.0-test631 csak készülékpróbára készült. A -test<PR> aláírt APK-pár külön csomagként (com.TrainPilot.com.sandbox, TrainPilot Test) települ. Az éles verzió megtartja az eredeti csomagazonosítót.

## A 290300 / 290302 tesztpár
- A kültéri edzés térképkerete, mérőcsempéi és kézi beviteli mezője az aktuális Liquid palettát követi. A térkép vezérlői fedő üvegfelületet, a sötét térkép a témához illő induló hátteret kap. Ellenőrizd a sötét és világos térképváltást, a teljes képernyőt és az útvonal olvashatóságát.
- Fekvő ismétléses, időzített és kétoldalas edzésnél az eszközváltó, az idő és a három művelet a közös alsó sávban van. Szűk helyen a sávon belül tördel. A Kezdőlap, Beállítások, Egészség, Naptár és Statisztika kijelölt csoportjai közös háttérlencsét kapnak. A sorok, mérési mezők és átméreteződő panelek könnyített rajzolást használnak.
- A színes műveletgombok Liquid alatt kapszula alakot és a saját színükhöz igazodó üvegfelületet kapnak. Ellenőrizd az Edzés elvetése megerősítést, a Folytatom az edzést gombot, a lenyíló menüket és a naptár, a nyelvválasztó, valamint a videó ablakait. A külön ablakok sötét, fedő felületet és fényes peremet kapnak.
- A Mai állapot otthoni csempéi sötétített üveget és közös háttérlencsét kapnak. Ellenőrizd a görgetést és az edzés felső, alsó és pihenőidős sávjait témaváltás és forgatás után. Fekvő kétoszlopos edzésnél a sávok külön helyet kapnak.
- Fekvő módban az aktív edzés jobb sávja alapméreten 112 helyett 76 dp. Az idő külön sorba került, a 48 dp-s gombok megmaradtak. Próbáld egyórás edzésnél és nagy betűkkel is.
- Liquid alatt nézd meg a Folytatás, a Coach-javaslat, az élő adatok lekérése és a Kamera/Galéria gombjait. A kis törlésikon is kapott üvegfelületet, a veszélyjelzés színe megmarad.
- Ellenőrizd a Fekete–ezüst témában a sablon alatti magyarázatot, a Mentés és Törlés fényét, a csukott Heti célok belső térközét és a Statisztika mindhárom lapjának igazítását álló és fekvő helyzetben.
- Fekvő módban a Programok és az aktív edzés oldalsó ikonjain hosszú nyomással megjelenik a művelet neve. Próbáld a könyvtár oldalsó szűrőit és a 3–4 oszlopos rácsot, valamint a Beállítások üveges kijelölését.
- Közös üvegkeret a Napló, Programok, egészségnapló és gyakorlatkönyvtár listáihoz. A Coach rögzített listája, gyors módok közös háttere, intervallum-előnézet és az edzés felső összesítője is csoportonként kap felületet. A mérés, energiatakarékosság és ablakhatár korlátozza az új optikát. A kezdőlap és a beállítások gyorsítása marad. Próbáld a gyors görgetést, keresést, sorok nyitását és átrendezését állva és fekve is.
- Mind a nyolc Liquid téma külön álló és fekvő hátteret használ. Ellenőrizd a Fekete–ezüst (33, korábban Grafit) és Feketecseresznye (39, korábban Rózsaszín) kiválasztását, forgatást nyitott lappal, energia- és kontrasztbeállításokat, valamint a listák görgetését. A tárolt azonosítók és az óra könnyű megjelenítése változatlanok.
- A gyakorlatvideók a könyvtár indítógombjával közös ▶ kapszulát használnak. A könyvtár listájában ez továbbra is edzést indít, a videó a ⋮ menüben van. Ellenőrizd az offline klipet és a YouTube-forrást edzés közben és a részleteknél is.
- A Programokban a gyakorlatnév saját sort, a videó ikon külön érintési területet kapott. Ellenőrizd a súly nélküli és egyoldalas gyakorlatokat és a videóforrásokat. A Kezdőlap és a Beállítások görgethető törzsében az üvegpanelek külön fénytörés nélkül készülnek. Hasonlítsd össze a görgetést az előző tesztpárral.
- Fekvő módban a fő blokkokat a bal oldali listán húzd át, a belső csempéket a jobb oldali előnézetben rendezd. Próbáld ki a mentést, visszaállítást és elvetést.
- A naptár hathetes hónappal is a rendelkezésre álló helyhez igazodik. Nagy betűnél és alacsony ablaknál továbbra is görgethető.
- Aktív edzést elhagyva a jobb oldali sávon találod az időt és az edzésműveleteket. Ellenőrizd a telefonos és órás vezérlést, valamint az álló nézetbe visszaforgatást.
- Az ikonok és elválasztók mellett ellenőrizd a Beállítások, privát galéria, lapszerkesztő, GPS és engedélyek belső térközeit mindkét tájolásban. A jóváhagyott üveghatást a Liquid Glass – Arany (40) témán próbáljuk. A háttér bordó és málna árnyalatú íveket, a beállítások barack árnyalatú kijelölést kapnak. Külön ellenőrizd az olvashatóságot, az energiatakarékos módot és a görgetést.

## A 289300 / 289302 tesztpár
- Az első indításkor bal oldalt az útmutató és a továbblépés, jobb oldalt a nyelv és a téma vagy a profilmezők láthatók. Az engedélykérések alatt külön sávban maradnak a műveletek.
- Az alapértelmezett kezdőlapon a rövid Coach-javaslat a program alatt van, a hat állapotcsempe a jobb oszlop tetején. A részleteket a javaslatra koppintva lehet megnyitni.
- A Programok bal oldalán választható ki a terv. Jobb oldalt felül az aktív program, alatta a kiválasztott nap gyakorlatai és a szerkesztés érhető el. A megtekintés önmagában nem aktivál programot.
- Az Edzés két címének közös a magassága. A Lépések és Kardió statisztikában balra kerülnek a kisebb összesítők és a kijelölt időszak, jobbra a grafikon.
- A Beállítások bal oldalán hét kategória közül választhatunk, jobb oldalt a kiválasztott rész jelenik meg. A külön ablakok és rendszerengedélyek megmaradnak.

## Döntések

- A felső navigáció 660 dp hasznos szélességtől egy sorba kerül fekvő ablakban. Az alsó navigáció felhasználói beállítása elsőbbséget kap. A kijelzőkivágás melletti helyet a fejléc levonja.
- A kétpaneles töréspont 680 dp, 100% feletti betűméretnél arányosan nő. Széles ablakban az átrendezhető lista és a csempe-előnézet egymás mellett látható. A mentett egyéni sorrendet balról jobbra, oszloponként olvassuk.
- A fő Activity kezeli a tájolás és ablakméret változását. A Compose az új ablakhoz igazodik. A nyelv- és témaváltás, a folyamat újraindítása és a mérés tulajdonjoga külön eset. A GPS és az óra mérési logikája nem változott.

## Lefedettség

| Nézet | Változás |
|---|---|
| Kezdőlap, Edzés, Fejlődés, Egészség | Két oszlop közös görgetéssel. A napi állapot és a heti célok az alapértelmezett egészségoldalon egymás mellett jelennek meg. |
| Napló, Gyakorlatkönyvtár | Választó vagy szűrők balra, tartalom jobbra. |
| Naptár | Külön görgethető hónap és tervezés, visszaállítható naptárpiszkozatok. |
| Súlyzós, időzített, kétoldali mérés | Gyakorlat és mérési adatok külön listában, közös alsó vezérléssel. |
| GPS és naplózott útvonal | Térkép balra, adatok jobbra. Élő GPS-nél a vezérlés a mérőszámok görgetése közben is látható. |
| Coach, profil, összegzés, intervallumok, eszközök, mentés, engedélyek, naplórészletek | Két listapanel a megfelelő szélességű teljes oldalakon. A keskeny, beágyazott lapokon marad az eredeti elrendezés. |
| Gyakorlat részletei | Adatlap és végrehajtás egymás mellett teljes oldalon. |

## Ellenőrzés és következő kör

1. GitHub Actionsben az aktuális SHA-n fusson a teljes regresszió. Ellenőrizd a nyers JUnit XML-eket, külön a LandscapeNavigationRegressionTest és a CalendarCompactViewportRegressionTest eseteit.
2. A telefonos előnézeti workflow-ban a PhoneVisualPreviewJvmTest nyolc fekvő képet készít 852 × 393 és 852 × 363 dp méretben. A landscape-home, landscape-liquid-settings, landscape-live, landscape-editor, landscape-training, landscape-steps, landscape-strength és landscape-gps kimeneteket ellenőrizd. Az aktív nézetekben a felső mérési sávot is kirajzoljuk. A képek demóadatokat használnak.
3. Valódi telefonon próbáld mindkét forgásirányt, kamerakivágással, navigációs gombokkal, nagy betűkkel és megnyitott billentyűzettel. Ellenőrizd a profilmezőket, az aktív szerkesztést, a sorozatokat, a stopper és a GPS folytonosságát, valamint az órás vezérlést. A forgatás után ne induljon dupla mérés, és ne változzon az edzésazonosító.
4. További vizuális munka a külön lapokon és párbeszédablakokon, a nyelv- és témaválasztón, a privát fotókon, a pulzus- és testsúlyrészleteken, a teljes képernyős térképen és az alsó navigáción. Ellenőrizd a széles listák görgetési pozícióját is, ha nyitott szerkesztés közben szűkül az ablak.

### Elkülönített készülékpróba
- Mindkét eszközön a TrainPilot Test induljon. A telefon és az óra közötti megnyitást a `trainpilot-test://wear` séma választja el a Play-verziótól. Az engedélyek és a helyi adatbázis külön élnek.
- A próba idejére maradjon kikapcsolva a Drive-szinkron, az egészségadatok írása és a naptárexport. A külső fiók nem válik külön a csomagváltástól. A Google-térképhez és a bejelentkezéshez szükség lehet az új csomag és a tanúsítvány regisztrálására.
- Próbáld ki az álló–fekvő váltást edzés közben és a visszaváltást is. Az idő, a kiválasztott gyakorlat és a mérés vezérlése maradjon meg.
