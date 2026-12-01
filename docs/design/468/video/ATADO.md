# TrainPilot #468 – videós gyártási átadó

A [#471-es draft PR](https://github.com/fuloplevente1998/Native-AI-Studio/pull/471) `design/468-exercise-stills` ágáról indulj. A kattintható referenciakészlet 140 fotórealisztikus állóképet tartalmaz. A [T-rudas MP4](t-bar-row/t-bar-row.mp4) 90 képkockás, 24 fps-es H.264-próba. A [Blender-jelenet](t-bar-row/t-bar-row.blend) a 37 előre kiszámolt emelési pózt alakváltozatként tárolja. A videó a visszaengedést ezek fordított sorrendjéből mutatja. A [WebP](t-bar-row/t-bar-row.webp) a felső helyzet képkockája. A pilot képfelbontása 784×576. Az ember stilizált, a sorozat végleges karaktere és a szakmai mozgásellenőrzés még nyitott.

A pilotnál a hátsó landmine-csap, a kézfogás és a tárcsa íve együtt lett beállítva. A 37 különböző pózban a testrács és az eszköz metszését ellenőriztük. A Blender-fájlban a mozgás alakváltozatokba van sütve, ezért a következő gyártási szakaszhoz külön csontvázat, fogantyúhoz kötött kézvezérlést és forgáspont köré szervezett eszközöket tervezz. Értékeld külön, hogy a jelenet mely részei használhatók közvetlenül.

## Tervezési feladat

1. Olvasd el az `AGENTS.md` előírásait, a `HANDOFF.md` #468 szakaszát és a kódtérkép releváns sorait. A forrás a natív katalógus és a [képek manifestje](../manifest.json). Az ID-k maradjanak a képek, videók és variációk közös kulcsai.
2. Állíts elő egy tervet a közös sportolómodellről, stúdióról, mozgáscsaládokról és eszközökről. Térj ki a kontaktusokra, a kéz- és lábcélpontokra, a rögzített csigákra, a forgó gépkarokra, az álló tartásokra, valamint az egyoldalas mozdulatok és a ciklikus kardió eltérő igényeire. A fotószerű megjelenés a teljes sorozat látványcélja. Értékeld a Blenderes és az AI-videós gyártást az alábbi elfogadási feltételek szerint. Becsüld a művészi munka és a renderelés igényét mért próbaadatból.
3. Készíts 140 soros TSV- vagy JSON-leltárt. Minden sorban legyen `exercise_id`, `family`, `template`, `equipment`, a sablontól eltérő mozgás vagy fogás, kameranézet, ellenőrizendő kontaktus és prioritás. Minden katalógus-ID szerepeljen pontosan egyszer. Válassz 6–10 eltérő mozgásból második próbacsomagot. A T-rúd mellett legyen benne legalább gép, saját testsúlyos mozdulat és ciklikus vagy statikus gyakorlat.
4. Rögzítsd a Blender → képkockák → MP4/WebP folyamatot, a fájlneveket és a CLI-ellenőrzéseket. Méréssel válassz felbontást, fps-t, méretkeretet és appbeli tárolást. A szakmai ellenőrzés térjen ki a mozgástartományra, a támaszra, a fogásra, az eszköz geometriájára és a test–eszköz áthatolásra. A mobil ellenőrzés térjen ki az olvashatóságra, a tényleges Android-lejátszásra és az offline működésre.
5. A tervezési szakasz eredménye az áttekinthető gyártási terv és a teljes gyakorlatlista. Az eszközválasztást és a próbacsomagot értékeld a videósorozat gyártásának indítása előtt.

## AI-videó mint gyártási lehetőség

AI-videó is választható a 140 gyakorlat elkészítéséhez, ha a sorozat egységes, és minden klip olyan, mintha ugyanaz a profi személyi edző mutatná be a gyakorlatot. Használj közös karakterreferenciát. Az arc, a testarányok és a megjelenés az egyes klipek képkockái között és a teljes sorozatban is legyenek következetesek.

- Minden klip a katalógusban szereplő valódi gyakorlatot és a megfelelő változatot mutassa. Ellenőrizd a teljes ismétlést vagy tartást, a kezdőhelyzetet, a mozgástartományt, a tempót, a fogást és a támaszpontokat.
- A test, az arc és az eszköz geometriája maradjon stabil. A kéz tartsa a fogantyút, a rúd vagy a kábel a valós pályáján mozogjon, az eszköz és a test felületei ne hatoljanak át egymáson.
- A 6–10 klipes próbacsomagban hasonlítsd össze a módszereket azonos feltételekkel. A T-rúd mellett olyan nézeteket és gyakorlatokat is válassz, ahol az arc, a kéz és az eszköz részben takarásba kerül. Mérd az elfogadott klipek arányát, az újragenerálás idejét és költségét.
- A teljes gyártás előtt értékeld a próba eredményét. A 140 klip mindegyikét egyenként ellenőrizd normál tempóban, a kétes részeket képkockánként, és hasonlítsd az edzőt a közös karakterreferenciához. A szakmai jóváhagyást gyakorlat-ID szerint rögzítsd. Ha az AI-videós módszer nem tartja megbízhatóan a karaktert vagy a mozgást, használd a Blenderes gyártást.

## Kis kontextussal dolgozni

- `python3 docs/design/468/video/inventory.py` csak ID-t, eszközt és mozgásmintát ad. A mozgáscsaládok automatizálható első csoportosításához ezt használd. `python3 docs/design/468/video/inventory.py t-bar-row seated-leg-curl` két célzott katalógusleírást ad.
- A 140 kép helyett először a katalógusleírásból dolgozz. Csak döntéshez szükséges képeket és néhány ellenőrző képkockát nyiss meg. Lefedettséget, metaadatot, ellenőrző összeget és renderidőt helyi parancs ellenőrizzen.
- Használd a kézzel indítható `/trainpilot-video-plan` Claude Code skillt. A fontos döntéseket és az éppen vizsgált ID-ket a tervbe írd, így a következő munkamenet kevés kontextusból folytathatja. A sebesség és költség függ a választott Claude-modelltől és az eszközhívásoktól. Adj rövid összefoglalót, a részleteket tartsd a tervfájlban.

## Eszközök és források

| Eszköz | Szerep |
| --- | --- |
| [Blender](https://github.com/blender/blender) | Helyi jelenetszerkesztés, animáció, háttérben futó render. A pilot Blender 4.3.2-vel készült. |
| [FFmpeg](https://github.com/FFmpeg/FFmpeg) | MP4-kódolás, képkocka kivágása, `ffprobe` és hibára leálló visszafejtés. |
| [Open Image Denoise](https://github.com/RenderKit/oidn) | Opcionális zajszűrés CPU-render után. A pilotnál külön OIDN 2.5.1 futott. |
| [MakeHuman](https://github.com/makehumancommunity/makehuman) | A pilot módosított alapmodelljének forrása. A felhasznált `base.obj`, `caucasian-male-young.target`, `default.mhskel` és `default_weights.mhw` CC0 jelölésűek. A külön letöltött karakter, ruha és animáció licencét eszközönként rögzítsd. |
| [Claude Code Skills](https://code.claude.com/docs/en/skills) és [Anthropic Skills](https://github.com/anthropics/skills) | A helyi skill formátuma és példák. A hivatalos `skill-creator` használható további munkafolyamatokhoz. A videós tervhez elegendő a repóban lévő skill és a helyi CLI. |

Külső Blender-bővítményt vagy médiaskillt csak konkrét hiányzó képességhez értékelj. Az ellenőrzéshez nézd meg a licencet, a futtatott kódot és a Blender-verziót. Referenciaoldalról származó meglévő videó vagy modell felhasználásához ellenőrizd a jogokat.
