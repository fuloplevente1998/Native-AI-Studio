# TrainPilot gyakorlatvideók videóalapú mozgásrögzítéssel

A [#468 gyakorlatvideók](https://github.com/fuloplevente1998/Native-AI-Studio/issues/468) és a [#481 T-rudas pilot](https://github.com/fuloplevente1998/Native-AI-Studio/pull/481) közös gyártási terve. Alap: a `2f6ba7fb` main 140 gyári exercise ID-ja, a [140 állókép](../manifest.json), a [meglévő gyakorlatonkénti terv](exercise-video-plan.tsv) és a #481 `9efdc7ae6` pilotja. Felmérés: 2026-12-01.

Az elkészült mozgáspróbák: [bicepszezés](mocap/README.md), [ülő lábhajlítás](mocap/SEATED_LEG_CURL.md) és [fekvenyomás](mocap/BENCH_PRESS.md).

## Videóforrások

A [forrásjegyzék](motion-capture-sources.tsv) mind a 140 azonosítót lefedi. Minden gyakorlatnál megvan a jelenlegi hivatkozás, a pontos változat, a kamera, a kritikus kontaktus és a tervezett capture út. Több jelölt esetén egy azonosító több sorban szerepel. A jelenlegi referenciákból 135 YouTube-link és 5 Muscle & Strength útmutatóoldal. Ezek a meglévő katalógusból jönnek. A lejátszás, a teljes gyakorlatváltozat és a feldolgozási jog egyedi ellenőrzésre vár.

**73 gyakorlathoz 102 új videójelölt** szerepel, ebből 72 gyakorlathoz találtam legalább egy forrásoldali nyílt vagy közkincs jelölésű lehetőséget. A fennmaradó 67 gyakorlathoz saját felvétel vagy az alkotótól engedéllyel kapott eredeti fájl van előirányozva. A 73 között is lehet csere: a jelöltség a forrás, a fájlonkénti licencjelölés és a katalógus szerinti változat előszűrését jelenti. Hét klipből ellenőriztem több mintaképkockát, a végleges feldolgozási és technikai jóváhagyás minden klipnél külön lépés.

| Forrás | Talált videójelölt | Ellenőrzés |
| --- | ---: | --- |
| [wger videó API](https://wger.de/api/v2/video/) | 49 | A konkrét fájl licencazonosítója CC BY-SA 4.0, a szerző a fájlrekordban van. Átdolgozás és terjesztés előtt dokumentáld az attribúciót és az alkalmazandó azonos licencet. |
| [Workout Free Videos](https://github.com/namnq/workout-free-videos/tree/c47c87fb7e0ddd273ecf3065bd591e2614c72afa) | 23 | A kiadó CC0-val jelöli a videókat. Ellenőrizd a kiválasztott klip eredetét és a mozdulatot. |
| [DVIDS](https://www.dvidshub.net/about/copyright) | 17 | A videóoldalon szerepel a Public Domain jelölés. Tartsd be a közölt feltételeket, és ellenőrizd a személyre, jelzésekre és a hozzáférésre vonatkozó feltételeket is. |
| [Your Move](https://ymove.app/free-exercise-videos) | 9 | Ingyenes, attribúcióhoz kötött kereskedelmi felhasználás. A konkrét mozgáskinyerési és feldolgozási feltételeket tisztázni kell. |
| [Wikimedia Commons](https://commons.wikimedia.org/) | 4 | Egyedi fájlonkénti licencjelölés. A Commons közvetlen keresése 28 azonosítónál adott választ, 112-nél a lekérdezés hibázott. A hiány ezért csak ennek a felmérésnek az eredménye. |

A választott fájl mellé rögzítsük a pontos URL-t, kiadót, licencverziót, attribúciót, elérési dátumot, SHA-256-ot, a használható időszakaszt és a gyakorlatváltozatot. A szereplő arcát, hangját és a helyszínt nem visszük át. Saját felvételnél a szereplő hozzájárulása térjen ki a mozgás feldolgozására és az appbeli felhasználásra. A nyílt licencű anyagnál ellenőrizzük a tényleges jogosultat és a kiválasztott eszköz feltöltési feltételeit. [YouTube licenctípusok](https://support.google.com/youtube/answer/2797468) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

## Egyetlen TrainPilot-sportoló

A meglévő képek adják az arc, a haj, a testalkat, a ruha és a stúdió megjelenését. Referencianézet: [teljes alak és öltözék](../stills/db-curl.webp), [arc és felsőtest](../stills/hip-adduction-machine.webp), [oldalprofil](../stills/plank.webp), [háromnegyedes nézet](../stills/t-bar-row.webp), [hátsó nézet](../stills/seated-leg-curl.webp). A cél a képeken látható, rövid sötét hajú, sportos fizikumú szereplő, sötét petrol pólóval, antracit rövidnadrággal, világosszürke cipővel és sötét petrol stúdióval.

1. A #481 MakeHuman CC0 alaphálóját és 163 csontos rigjét használjuk technikai alapnak. Az arcformát, hajat, testarányokat, bőr- és ruhaanyagokat egyszer illesztjük a referenciákhoz. A jelenlegi righez tartozó stilizált felület a pilot kiindulása. A 2D fotók vizuális referenciát adnak a 3D modell kézi illesztéséhez.
2. Jóváhagyásra ugyanabban a fényben készül teljes alakos elölnézet, háromnegyedes és oldalnézet, valamint arcközeli. Az eltérő pózok és perspektívák miatt ugyanazt a jóváhagyott fej- és testmodellt használjuk minden kliphez. Az aktív gyakorlat felvételéből csak a csontváz mozgását vesszük át.
3. A jóváhagyott rig, anyagok, ruha és világítás verzióját rögzítjük. A jelenet változó elemei a póz, a gyakorlat eszköze és az olvasható kameranézet.

## Capture és feldolgozás

1. **Bemenet.** Egy tiszta, teljes ismétlést keresünk. Saját forgatáson 2–3 ismétlés, stabil állvány, teljes test és eszköz, legalább 1080p/30 fps. Gyors ugrásnál 60 fps javasolt. A gép, a végtagok vagy a súlyok takarásánál szinkronizált oldal- és háromnegyedes nézetet veszünk fel. A felvételi kamera az ízületek és kontaktusok láthatóságát szolgálja, a kész klip kameráját a táblázat rögzíti.
2. **Mozgáskinyerés.** Egy és ugyanazon tiszta rövid klipen hasonlítjuk össze a két elérhető videóalapú eszközt, majd a kevésbé javítandó változatot exportáljuk FBX/BVH formában. A választáshoz elég a testcsontváz és az animációs export. [Rokoko Vision](https://www.rokoko.com/products/vision) · [DeepMotion Animate 3D](https://deepmotion.com/animate-3d)
3. **Átvitel Blenderbe.** Egyszer beállított csonttérkép, alaphelyzet, skála és gyökérmozgás a közös karakterhez. A capture-re kerül a kontaktusok utómunkája: kéz a súlyon/fogantyún, talp a padlón vagy talplemezen, szükség szerint hát, térd és könyök a támaszon. A gép, rúd, szalag vagy pedál mozgását külön korlátozzuk a valós tengelyre vagy pályára.
4. **Rövid, néma bemutató.** Egy kontrollált ismétlés, jól olvasható kezdőhelyzettel, visszaengedéssel és hurokhatárral. Tartásnál stabil póz, ismétlést igénylő mozgás nélkül. Kiindulási profil a #481 mért 784×576, 24 fps H.264 + WebP poster. A méretet és az eszközön futó megjelenést a pilotban mérjük.
5. **Minőség és költség.** Gépgeometria, fogás, valós mozgástartomány, kezdő/végpóz, ütközés, talpcsúszás, billegés, valamint azonos arc/test és olvashatóság. Külön mérjük az emberi előkészítés és javítás idejét, valamint a renderidőt. A gyorsulást a #481 kézi mozgásához és kapuihoz hasonlítjuk. A 140-es sorozat csak a pilot szakmai, karakter- és mobilos elfogadása után skálázandó.

## Első gyártási próba

Az első összevetés a `db-curl` egyszerű mozgása és a `t-bar-row` pontos változata, majd a meglévő nyolctételes pilot következik.

| Gyakorlat | Bemenet és döntés | Blenderben ellenőrizendő |
| --- | --- | --- |
| `db-curl` | [wger #224](https://wger.de/api/v2/video/224/) mintaképkockái oldalról mutatják a kart. Ha a kétkezes fázis vagy a lábvágás gondot okoz, saját teljes alakos felvétel. | Könyök a törzs közelében, két súlyzó külön, csuklóforgás és álló talpkontaktus. |
| `t-bar-row` | Saját felvétel azonos V-fogantyúval, vagy az alkotótól kapott eredeti. [A Commons T-rúd találata](https://commons.wikimedia.org/wiki/File:How_to_do_a_T-Bar_Row_in_strength_training_workouts.webm) más gépet mutat. | Hátsó fix forgáspont, közös rúd/fogantyú mozgás, kézkontaktus, tárcsa és törzs közötti távolság. |
| `seated-leg-curl` | [wger #213](https://wger.de/api/v2/video/213/) ülő gép látható, alternatíva a CC0 katalógusban. | Térd és géptengely egyezése, görgő kontaktusa, kétoldaliság. |
| `bench-press` | [FitnessScape, CC BY 3.0](https://commons.wikimedia.org/wiki/File:Bench_press_-_exercise_demonstration_video.webm). Két mozgó tárcsaagy követhető fix kamerából. | Rúd két kézben, támaszok és talpak, rúd mellkasi pályája. |
| `arnold-press` | Saját teljes alakos, háromnegyedes és oldalnézet. A [DVIDS nyílt videója](https://www.dvidshub.net/video/636919/dumbbel-arnold-press) ülő változatot mutat, a gyári gyakorlat álló. | A két kéz és a súlyzó forgása, külön pályák, nincs fejbe érés. |
| `plank` | [DVIDS](https://www.dvidshub.net/video/871026/plank-instructional-video) pózreferencia. | Váll–csípő–boka vonal és könyök/talp kontaktus, stabil tartás. |
| `cycling` | Saját oldal- és háromnegyedes felvétel ülő pedálozásról, pontosan rögzített hajtáspályával. | Pedálfázis, talp/pedál, nyereg és kormány kontaktus; ellenoldali egyezés. |
| `face-pull` | [wger #251](https://wger.de/api/v2/video/251/) közelről mutatja a húzást. Teljes alakos forrás vagy saját felvétel a lábakhoz. | Kötél két vége, stabil talp, feszes kábel, fej felé vezetett könyökpálya. |
| `one-arm-row` | [wger #96](https://wger.de/api/v2/video/96/) támaszos evezés, ellenőrizendő a padon lévő térd és a teljes képkivágás. | Támaszkéz, támasztérd és talp a katalógus szerinti elhelyezésben, stabil törzs. |

Az elfogadott mozgások után azonos beállítással kötegelhetők a szabadsúlyos, gépes/csigás, gumiszalagos, talajos és ciklikus mozgáscsaládok. A #481-ben a T-rudas összehasonlítás, a #468-ban a karakter és a lefedettség követése marad.
