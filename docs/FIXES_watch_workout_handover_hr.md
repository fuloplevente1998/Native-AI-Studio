# Óra edzésképernyő: Átvétel/Átadás + pulzus „Mérés indul…”

Jóváhagyott mockup 4 (1–4. panel). Szinkronprotokoll (ownership/epoch/ACK/tombstone) nem változik: a gombok a
meglévő `wearHandoverDispatch` belépési pontot hívják (`WearOwnership193.request`, ill. telefonos megnyitás);
függő átadásnál a meglévő `WearHandoverPendingScreen` és a folytatási token (`wearHandoverResumeToken`) marad.

| # | Hol | Megoldás | Állapot |
|---|-----|----------|---------|
| 1 | Edzésképernyő (erő, stopper, automata) | A fejléc („1/3 · Sorozat 2/3”) alatt: telefon vezérel → kitöltött „⌚ Átvétel”; óra vezérel → halvány körvonalas „📱 Átadás” (`WearHandoverTone.OUTLINE`, szöveg a téma szövegszínével); függő állapot → meglévő „Átvétel kérése…/Átadás folyamatban…”. 30 dp pill, az érintési cél is 30 dp (nem 48; a raw clickable nem bővít – fizikai órán ellenőrzendő), a „Kész” a rögzített alsó helyen marad. Csak ahol a súly/ismétlés sor is elfér (`wearHandoverChipFits`, test ≥100 dp × betűskála); a „Legutóbb” sor enged elsőként. Kis (≈192 dp) kijelzőn a gomb nem fér el: ott az overlay középső gombja és a menü a belépési pont | kódolva (CI) |
| 2 | Vezérlő-overlay | A középső „↗ Telefon” helyén „⌚ Átvétel” (ill. „📱 Átadás”, függőnél „…”); alatta csak „■ Vége” (a levágott „📱 Telefo…” gomb kiesik). Ha a középső helyet a meglévő Szünet foglalja, az átvétel/átadás az alsó sorban marad a „Vége” mellett (nincs duplikáció, nincs funkcióvesztés). Régi (nem #193) edzésnél változatlan | kódolva (CI) |
| 3 | Edzésmenü | „Vezérlés telefonon” helyett ugyanaz az Átvétel/Átadás gomb (#193); a Szünet megmarad. Régi protokollnál a régi sor | kódolva (CI) |
| 4 | Szöveg | `WearOwnershipText193`: `takeOverShort`/`giveShort` hu/en/de/ro (overlay felirat); a wear `res/values` nem tartalmaz ilyen szöveget | kódolva (CI) |
| 5 | Pulzussor | „♥ Mérés indul…” az első ~7 mp-ben érték nélkül, „♥ 72 bpm” értéknél, „♥ – nincs jel” 7 mp után vagy ismerten nem elérhető érzékelőnél / lezárt mérésnél. Hiányzó mérés soha nem 0 | kódolva (CI) |
| 6 | Gyökérok: „acquiring” felülírás | (a) A `WearHealthService.checkSensorHealth(force=true)` minden ismételt indításkor (`startHealthIfEnabled` sok helyről) a friss „available” állapotot „acquiring”-re írta → a mért érték a következő mintáig eltűnt. Most csak elakadt (>15 mp) vagy még nem érkezett frissítésnél jelöl „acquiring”-et (`wearAvailabilityAfterOwnershipCheck`). (b) A 7 mp-es horgony nem a Compose `remember`-ben, hanem edzésenként folyamatszinten él (`WearPulseWaitClock`): újrakomponálás/visszatérés nem indítja újra az „indul” állapotot; érték után a hiány azonnal „nincs jel”, kivéve tényleges újraindulást (`starting`/`reconnecting`) | kódolva (CI) |
| 7 | Teszt | `WearWorkoutHandoverHrTest` (gomb ↔ állapot és tónus, meglévő dispatch, elférés, overlay középső hely/duplikáció, nyelvi kulcsok, indul→érték→nincs jel, nem 0, újrakomponálás, újraindulás, érzékelő-ellenőrzés); `WearScreenAuditTest` +2 overlay képernyő (telefon/óra tulajdon) | CI-re vár |

Nem ellenőrzött: fizikai óra (érintési cél, kis kijelzős elhelyezés, a Health Services tényleges első mintaideje).

| 7 | Edzés alsó sor, „Telefonra vár” | A letiltott „… Telefon” felirat helyett „… Vár” (hu/en/de/ro); az Átvétel pill a fejlécben van, a hely és a „Kész” helye változatlan | kódolva (CI) |
