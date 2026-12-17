# Drive-összefésülés (GoogleSyncMerge18) – terv, kód nélkül

Állapot: TERV, jóváhagyásra vár. Nincs kódváltozás, nincs migráció. Forrás: `app/src/main/java/com/repforge/app/GoogleSyncMerge18.kt` (427 sor), `GoogleSyncRepository.kt`, `GoogleSyncTransport.kt`.

## 1. Mi működik ma (megőrzendő)
- Eszközönként a legfrissebb pillanatkép (`selectSnapshots18`) + legfeljebb 48 archív.
- Sorszintű, azonosító alapú összefésülés: `history` (törlési jelölők + kulcsok), `weights` (`NativeWeightTombstones18` unió), `loosePhotos`, `scheduled`.
- Hárompontos (local / remote / base) döntés a kulcsokra.

## 2. A rés
A `settings`, `exercises`, `programs`, `activeProgramId`, `exerciseFavorites`, `plan`, `plannerSettings`, stúdió-beállítások, célok kulcsonként EGÉSZBEN döntődnek (`mergeSync18` 102–130. sor). Ha két eszköz ugyanabban a körben MÁS programot / gyakorlatot módosít, az egyik oldal teljes változata vész el (`baseVal` alapján az egyik nyer, `preferLocalOnConflict` dönt egyenlőtlenségnél). Törlés sem megkülönböztethető a „még nem érkezett meg"-től (nincs jelölő a programra/gyakorlatra).

## 3. Javasolt irány (kis lépések, mindegyik külön PR, mindegyik előtt adatmentő teszt)
1. **Mérés/teszt először:** táblázatos JVM-tesztek a mai viselkedésre (két eszköz, A programot szerkeszt, B másikat; törlés + szerkesztés; üres base). A mai hibák rögzítése, nem javítás.
2. **`programs` elemszintű összefésülése** stabil azonosító szerint (azonosító + `updatedAt`/verzió, ha van; ha nincs, base-diff elemenként). Új elem: unió; mindkét oldal módosítja ugyanazt: preferLocal marad; csak az egyik: az nyer.
3. **Törlési jelölők programra/gyakorlatra** (mint a testsúlynál: `Marker` unió, lejárati ablakkal) – különben a törölt elem visszatér.
4. **`exercises`** ugyanígy; beépített (katalógus) gyakorlatot sosem törlünk.
5. **`exerciseFavorites`** halmaz-unió + törlési jelölő.
6. Skaláris beállítások (`settings`, `plan`) maradhatnak egészben, de kulcsonkénti (mező-szintű) 3-utas döntés javasolt; csak ha az 1. lépés teszt mutatja a kárt.

## 4. Kockázatok és kapuk
- Adatvesztés-érzékeny: csak additív, egyik lépés sem törölhet felhasználói adatot új szabállyal; a régi (egész kulcsos) út marad tartalék, ha az elemszintű összevetés hibát jelez.
- Pillanatkép-formátum visszafelé kompatibilis (új kulcsok opcionálisak); régi appverzió ne omoljon össze új kulcsoktól.
- Nem érintett: telefon↔óra szinkron (ownership/epoch/ACK/tombstone), aláírás, csomagnév.
- Bizonyíték: valódi JVM-tesztek (mindhárom shard), két eszközös forgatókönyvek, tartós mentés; készüléken két telefonos próba külön állapot.

## 5. Döntés kell tőled
- Mehet-e a 3. szakasz 1. lépése (csak tesztek, kódváltozás nélkül)?
- Törlési jelölők élettartama (javaslat: 90 nap, mint a súlyoknál – ellenőrizendő a kódban).
- Hány eszközzel számolunk (2–3) – ez adja a tesztmátrix méretét.
