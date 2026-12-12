# FIXES 180 – gyűjtő (1.7.5-test sorozat)

- A. Aktív edzés fejléckeret Liquid témában is látható (üveg-perem, mint a többi kártya).
- B. Órás státuszsor/átadósáv: belső tér 14×6 dp, a szöveg nem ér az ívelt kerethez.
- C. Teljes app átnézés: kis oldaltér (4–6 dp) a címkékben/jelvényekben/listasorokban 8–10 dp-re (Edzés napkártya jelvény, Napló, Program szerkesztő, Edzés-összegző, Beállítások nav, Könyvtár, Izomválasztó, Egészség rekordsorok, kompakt vezérlők).
- Nincs adat-, szinkron- vagy aláírás-változás.
- Kompakt vezérlők (StudioCompactControls) oldaltere marad 6 dp: a 260 dp/2× betű teszt szűk mezői ezt igénylik.
- D. Aktív edzés fejléc kompaktabb: keretpadding 10→8 dp, sorközök 10→6 dp (három edzéstípus). Gombok/sorok változatlanok.
- E. Órás mérés jelzése: normál esetben pötty + rövid felirat a kapcsoló és az idő között (zöld: mér, sárga: vár/szünet/folyamatban); a teljes szöveg csak hibánál (piros pötty + sor) vagy szűk/nagybetűs elrendezésben jelenik meg. A teljes szöveg a képernyőolvasónak megmarad.
