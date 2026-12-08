# Óra átvétel/átadás gombok (1.6.7 marad)

Jóváhagyott mockup: watch-mockup3 (A–D). Új szinkronszabály, epoch, tombstone vagy ownership-logika nincs;
csak a meglévő belépési pontok (`WearOwnership193.request` az `onRequestOwnership193`-on át, telefonos megnyitás
`openOnPhone`) és a meglévő tartós állapot (`timerOwner`, `handoff193`/`WearOwnership193.pending`).

| # | Hol | Megoldás | Állapot |
|---|-----|----------|---------|
| 1 | Óra kezdőlap, futó #193 edzés | Telefon vezérel → „⌚ Átvétel” (meglévő átvételi kérés); óra vezérel → „📱 Átadás” (telefonos edzés megnyitása, ott „Edzés visszavétele”: a #193 protokollban mindig a cél kéri az átadást). 40 dp, 12 dp sarkú akcentgomb + 40 dp ⚙; ismert bontott kapcsolatnál az Átvétel tiltva (mint az OwnershipScreen193-on). A folytatás és a törlés a Menübe kerül (a számlap érintése nem folytat). Érintési méret: a jóváhagyott mockup szerint 40 dp (a 48 dp-s célnál kisebb). Régi (nem #193) edzésnél a korábbi gombsor változatlan | kódolva (CI) |
| 2 | Vezérlő-overlay | Előző/Szünet/Következő alatt egy sorban „📱 Telefonra” (ill. „⌚ Átvétel”) és „■ Vége” (meglévő `onFinish` → mentés előtti előnézet, változatlan feltétel). Elvetés és edzésmenü az 1. oldalon/Menüben; régi protokollnál a régi sor marad | kódolva (CI) |
| 3 | „Átvétel kérése…” | `handover193` útvonal: pörgő + szöveg + „‹ Vissza”. Kilépés csak tartós állapotváltásra: óra átvette → szünetelő edzés (onnan folytatható), telefonra került / edzés vége → kezdőlap. Függő átadásnál (handoff193 target=phone) „Átadás folyamatban…” a meglévő „pending” szöveggel | kódolva (CI) |
| 4 | Szöveg | hu/en/de/ro a `WearOwnershipText193` mintájával | kódolva (CI) |
| 5 | Teszt | `WearHandoverButtonsTest`: gomb ↔ tulajdonosi állapot, a gomb a meglévő függvényt hívja, kilépési szabály, nyelvi kulcsok | CI-re vár |

Ismert korlát: sikertelen kérésnél (pl. nincs kapcsolat) a meglévő Toast jelez, a visszajelző képernyő a „‹ Vissza”-ig marad.
Fizikai órás teszt nem történt.
