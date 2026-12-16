# Dizájnelem: lágy szél-átmenet (fade) görgetett tartalmon

Állapot: rögzített dizájnelem (felhasználói döntés, 2026-12-16). Már használja: az adatvédelmi szöveg
(FIXES 198, `SettingsMainScreen.kt`) és a Programok lista alja az „Új program” felett (FIXES 200,
`ProgramsListScreen.kt`). Új helyre csak jóváhagyott mockup után kerül.

## Mit csinál
- `Modifier.scrollEdgeFade(top, bottom)` (`app/.../ui/components/ScrollEdgeFade.kt`): a görgetett nézet
  saját tartalma a szélén átlátszóba fut. A mögötte lévő háttér, panel vagy üveg nem halványul.
- Csak akkor él, ha arra még van görgethető tartalom (`canScrollForward` / `canScrollBackward`), különben 0 dp,
  így az első és az utolsó sor mindig teljesen látszik.
- Méret: alul 24 dp (gomb vagy sáv felett), felül 16 dp (rögzített fejléc alatt).

## Szabályok
1. Nézetablakonként egy réteg (Offscreen + DstIn). Soronként vagy kártyánként soha: a soronkénti
   effekt Liquidon akadozott (#397/#422, FIXES 199).
2. Élő üveg alatt nem halványít (Liquid fejléc és alsó nav lencséje: `glassUnderlap`; mérőképernyők:
   `measurementChrome`). Ott az üveg adja az átmenetet, és a lencsének kell a tartalom. Ezeken a helyeken
   csak a nem élő úton (lapos téma, Liquid optika ki, akkukímélő) jöhet szóba.
3. Adatot nem takar: grafikon, naptárrács és mért érték nem halványul, mert a halvány érték nem tűnhet
   hiányzónak vagy 0-nak.
4. Nem pótolja a sáv vagy a panel hátterét. A közös panel (FIXES 200 `bottomInPanel`) és a fade együtt adja
   a lágy átmenetet.
5. Új helyen előbb mockup, aztán forrás-őr regressziós teszt és CI-előnézet lapos sötét és világos témán.
   A Liquid kinézetet készüléken kell külön ellenőrizni.

## Jelöltek (javasolt sorrend)
| # | Hely | Mi halványul | Miért jó | Megvalósítás | Kockázat |
|---|---|---|---|---|---|
| 1 | Közös űrlaplapok: `TrainPilotFormSheet` (12 hívás), `TrainPilotFullHeightFormSheet` (2) | a mezők alja a Mentés/Mégse felett, a teteje a cím alatt | hosszú űrlapnál most élesen vág a gombsornál | egy központi módosítás: a görgetési állapot kiemelése; ahol a tartalom maga görget (`scrollText = false`), ott nem | alacsony |
| 2 | Gyakorlatkönyvtár a rögzített „N gyakorlat” sor felett (`exercise_library_fixed_queue`) | a lista alja | ugyanaz a minta, mint a Programoknál | LazyColumn `canScrollForward`; Liquid élő úton az üvegsáv alatt nem (2. szabály) | alacsony–közepes |
| 3 | Coach tanácslista panel (`studio_coach_advice_list`) | a panel alja, a teteje a rögzített fejléc alatt | ugyanaz a panel- és listaminta; most a panel széle vágja | `scrollEdgeFade` a LazyColumn-on | alacsony |
| 4 | Vízszintes chipsorok (könyvtárszűrők, Napló, Fejlődés, Egészség) | jobb és bal szél, ha arra még van chip | jelzi, hogy oldalra húzható | új vízszintes változat (`start`/`end`); a 28 vízszintes görgetésből csak a chipsorok, a pontos lista a mockup előtt készül | alacsony |
| 5 | Fő fülek a fejléc és az alsó nav vágásánál, nem élő úton (lapos témák) | a tartalom a nav felett és a fejléc alatt | lapos témán ma éles a vágás | `GlassAwareScaffold` tartalomdoboza; a görgetés végén a fülek alsó térköze legalább akkora, mint a fade | közepes: minden fület érint |
| 6 | Edzésképernyők a pihenő- és vezérlődokk felett (erő, időzített, kétoldalas) | a sorozatlista alja | a dokk nem vág bele a listába | csak lapos témán; Liquidon a mérőüveg a tartalomból dolgozik | közepes: edzés közbeni teljesítmény miatt csak készülékteszt után |

## Nem ajánlott
- Soronkénti vagy kártyánkénti fade, és üveganyag halványítása.
- Grafikonok, naptárrács, órás és mérési számok.
- Rövid, nem görgető tartalom.
- A Liquid élő fejléce és navja alatti fő tartalom (2. szabály).

## Következő lépés
A felhasználó kiválasztja a jelölteket, utána mockup készül (előtte/utána, lapos sötét és világos téma),
majd egy FIXES-kör egy ágon.
