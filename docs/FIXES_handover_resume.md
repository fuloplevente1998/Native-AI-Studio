# Átadás utáni folytatás (telefon, 1.6.7 eszközhiba)

Óra → telefon visszavétel után az edzés szünetel (#193: explicit Folytatás). Ownership/epoch/ACK/tombstone
szemantika változatlan; nincs automatikus folytatás, nincs új tartós mező.

| # | Hiba | Gyökérok | Megoldás | Állapot |
|---|------|----------|----------|---------|
| A | „Az edzésvezérlés átadása visszaigazolva…” kétszer: a felső „Vezérlés:” kártyában és nagy piros szövegként az edzésnézetben | A `statusBannerMessage`-t a ragadós `StudioWorkoutHandoverBar` (`workout_inline_status`) és az Erő/Idő/Kétoldalú képernyő is kiírta, utóbbi mindig `palette.danger` színnel | A három képernyőről kikerült a banner sora (a felső kártya mindig látszik az edzésnézet felett). A kártyában a szín `workoutBannerIsError`: SUCCESS/INFORMATION/RUNNING nyugodt, minden más (osztályozatlan, FAILED) piros marad. A visszaigazolás SUCCESS, az „ACK ellenőrzése…” RUNNING (`VmWatch.kt`) | kódolva (CI) |
| B | Visszavétel + Folytatás után a felső számláló (00:21) áll, „Órás mérés: nincs friss visszaigazolás”, csak kilépés/Folytatás vagy sorozat jelölése után frissül | A visszavett edzés szünetelve marad az edzésnézetben, ahol nem volt Folytatás: a folytatás és a mérés újrakérése csak a `returnToActiveWorkout`-ban (kezdőlap/élő sáv Folytatás) futott | A felső kártyában „Szünet” helyett „Folytatás ▶” (48 dp, `workout_resume_action`), ha a telefon vezérel, nincs függő átadás/mentés (`workoutNeedsPhoneResume`). Hívás: `resumeActiveWorkoutInPlace` → `pauseActiveWorkout(false)` (natív motor) → ugyanazon edzés/generáció mérésének újrakérése (`queueWatchMeasurementStart`), navigáció és backstack nélkül | kódolva (CI) |

Tesztek: `HandoverBannerOnceTest` (egyszer jelenik meg, színosztály, Folytatás feltétele, kattintásra a gyűjtött
pillanatkép azonnal fut), `HandoverResumeRegressionTest` (valódi telefon→óra→telefon napló + telepítés, majd
Folytatás: a UI által gyűjtött `ActiveWorkoutStore.snapshotFlow` is fut, a számláló nő, mérés kérhető; időzítős
visszaadással is).

Nyitott: UI-változás mockup nélkül készült (a meglévő „Szünet” sor helyén, a visszavétel-gomb mintájára);
fizikai eszközteszt hátra.
