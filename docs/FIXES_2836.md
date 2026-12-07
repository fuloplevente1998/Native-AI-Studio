# TrainPilot 1.6.1 (2836) · Készülékes hibapontok

Felhasználói próba, 2026. december 7. A pontos telepített build és az óratípus még egyeztetendő. A képernyőképek a visszajelzésben találhatók.

| # | Terület | Készüléken megfigyelt viselkedés | Elvárt működés | Állapot |
| --- | --- | --- | --- | --- |
| 1 | Google bejelentkezés és engedélyezés | Az első bejelentkezés után a TrainPilot „A Google nem tudta ellenőrizni az engedélyt” üzenetet adott. Bezárás és újrapróbálkozás után a Google Drive-mentés és a Google Naptár-szinkron is sikerült. | Első próbálkozásra befejezhető engedélyezés. Hiba esetén a megfelelő engedélyezési állapot és újrapróbálási lehetőség jelenjen meg. | Kódban javítva. Az átmeneti Google-státuszoknál egyszeri újraellenőrzés van. A készülékes eset pontos státuszkódja nem ismert. |
| 2 | Wear OS kezdőképernyő | Két „Telefon” feliratú gomb érhető el. A felhasználó nem talált „Indítás” vagy „Edzés indítása” műveletet. | Az elsődleges művelet az elérhető állapotot tükrözze. Indítható edzésnél az indítás, átvett edzésnél a folytatás legyen egyértelmű. Telefonos kiindulásnál egyértelmű telefonművelet látszódjon. | Kódban javítva. Várakozáskor egy telefonos művelet látszik. Valódi programnál Indítás, beérkezett edzésnél Folytatás jelenik meg. |
| 3 | Telefonról órára átadás és órás mérés | Az átadás és a mérés a Beállításokból és az Edzés felületéről sem indul. A telefon „Órás mérés ellenőrzése…” állapotot mutat. Az óra üzenete „Az edzés még nem érkezett meg. Ellenőrizd a telefon és az óra kapcsolatát.” | Az óra megkapja és visszaigazolja ugyanazt az aktív edzést. Az átadás és az órás mérés állapota a megfelelő visszaigazolásból jelenik meg mindkét belépőn. Az elakadásnál elérhető a visszatérés vagy újrapróbálás. | Kódban javítva. A telefon előre közzéteszi a kért edzést, az óra a választott telefon válaszát fogadja. A két belépő készülékes ellenőrzése nyitott. |

## Forráshelyek

- Google engedélyezés és hibaüzenetek. [GoogleSyncRepository.kt](../app/src/main/java/com/repforge/app/GoogleSyncRepository.kt) · [NativeGoogleAuthorizationPolicy.kt](../app/src/main/java/com/repforge/app/NativeGoogleAuthorizationPolicy.kt)
- Wear kezdőképernyő műveletei. [WearHomeDashboard.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboard.kt) · [WearHomeDashboardState.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboardState.kt)
- A telefonos méréskérés és az órás visszaigazolás. [VmWatchMeasurement.kt](../app/src/main/java/com/example/ui/viewmodel/VmWatchMeasurement.kt) · [StudioWorkoutHandoverBar.kt](../app/src/main/java/com/example/ui/components/StudioWorkoutHandoverBar.kt)
- A Beállításokból indított átadás a megnyitott panel látható ablakát ellenőrzi. [VmWatch.kt](../app/src/main/java/com/example/ui/viewmodel/VmWatch.kt) · [WearSyncRepository.kt](../app/src/main/java/com/repforge/app/WearSyncRepository.kt)

## Aktív edzés gyakorlatlistája

- **Csere.** A rögzített sorozattal rendelkező gyakorlat cseréje megnövelte az aktív lista elemszámát. Az új gyakorlat a korábbi helyén jelenik meg. A korábbi gyakorlat felvett sorozatai az eredeti gyakorlatnál kerülnek a naplóba.
- **Eltávolítás.** A futó edzés gyakorlatválasztójában a kuka gombbal kérhető, megerősítéssel. A már rögzített sorozatok megőrződnek. Az utolsó gyakorlat cserélhető, az edzés pedig a szokásos művelettel befejezhető.

## Izomtérkép és megnevezések

- Az izomtérkép külön **Has** szűrőt és hasi kiemelést kapott. A **Törzs** továbbra is a tágabb csoport. A magyar gyakorlatlista és az edzés képernyője a gyakorlat konkrét célizmát jeleníti meg, például a Hasprésnél a **Has** megnevezést.

## Stopper és intervallumok

- A stopper az előre tervezett sorozatokat az elejétől mutatja. Rögzítés után a következő sorozatra áll. Az új sorozat külön művelettel adható hozzá.
- A rögzített egyoldali idő módosítható. Egyoldali és kétoldali sorozat eltávolítása megerősítést kér. A bevitt idő a sorozat adatait módosítja, a stopperrel mért tényleges munkaidő külön marad.
- A lenyitott intervallumbeállítások a közös jelölőnégyzetet és az app indítási, mentési, leállítási gombjait használják.

## Edzésösszegzés és utólagos visszajelzés

- Egy közös sávban szerepel az idő, a volumen vagy távolság és az energia. Az energiaforrás és a mérés minősége látható, az edzés mentése a képernyő alján elérhető.
- A gyakorlatonkénti visszajelzések kompakt sorokban látszanak. A külön panelen szerkeszthető választ és jegyzetet a Mentés rögzíti. Az Edzésfotók külön nyitható. [Jóváhagyott mockup](https://github.com/fuloplevente1998/Native-AI-Studio/issues/507)
