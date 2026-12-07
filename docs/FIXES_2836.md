# TrainPilot 1.6.1 (2836) · Készülékes hibapontok

Felhasználói próba, 2026. december 7. A pontos telepített build és az óratípus még egyeztetendő. A képernyőképek a visszajelzésben találhatók.

| # | Terület | Készüléken megfigyelt viselkedés | Elvárt működés | Állapot |
| --- | --- | --- | --- | --- |
| 1 | Google bejelentkezés és engedélyezés | Az első bejelentkezés után a TrainPilot „A Google nem tudta ellenőrizni az engedélyt” üzenetet adott. Bezárás és újrapróbálkozás után a Google Drive-mentés és a Google Naptár-szinkron is sikerült. | Első próbálkozásra befejezhető engedélyezés. Hiba esetén a megfelelő engedélyezési állapot és újrapróbálási lehetőség jelenjen meg. | Rögzítve. Az üzenet általános. Pontos Google státuszkód nélkül az ok nyitott. |
| 2 | Wear OS kezdőképernyő | Két „Telefon” feliratú gomb érhető el. A felhasználó nem talált „Indítás” vagy „Edzés indítása” műveletet. | Az elsődleges művelet az elérhető állapotot tükrözze. Indítható edzésnél az indítás, átvett edzésnél a folytatás legyen egyértelmű. Telefonos kiindulásnál egyértelmű telefonművelet látszódjon. | Rögzítve, készülékes reprodukció szükséges. |
| 3 | Telefonról órára átadás és órás mérés | Az átadás és a mérés a Beállításokból és az Edzés felületéről sem indul. A telefon „Órás mérés ellenőrzése…” állapotot mutat. Az óra üzenete „Az edzés még nem érkezett meg. Ellenőrizd a telefon és az óra kapcsolatát.” | Az óra megkapja és visszaigazolja ugyanazt az aktív edzést. Az átadás és az órás mérés állapota a megfelelő visszaigazolásból jelenik meg mindkét belépőn. Az elakadásnál elérhető a visszatérés vagy újrapróbálás. | Rögzítve. Az órás képernyő alapján az edzés fogadása még nyitott. A vezérlésátadást és az egészségügyi mérés visszaigazolását külön kell reprodukálni. |

## Forráshelyek

- Google engedélyezés és hibaüzenetek. [GoogleSyncRepository.kt](../app/src/main/java/com/repforge/app/GoogleSyncRepository.kt) · [NativeGoogleAuthorizationPolicy.kt](../app/src/main/java/com/repforge/app/NativeGoogleAuthorizationPolicy.kt)
- Wear kezdőképernyő műveletei. [WearHomeDashboard.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboard.kt) · [WearHomeDashboardState.kt](../wear/src/main/java/com/repforge/app/wear/WearHomeDashboardState.kt)
- A telefonos méréskérés és az órás visszaigazolás. [VmWatchMeasurement.kt](../app/src/main/java/com/example/ui/viewmodel/VmWatchMeasurement.kt) · [StudioWorkoutHandoverBar.kt](../app/src/main/java/com/example/ui/components/StudioWorkoutHandoverBar.kt)
