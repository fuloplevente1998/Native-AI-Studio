# TrainPilot 1.8.1 utáni átnézés – javítások

Verzió: **1.8.2** – telefon `288700`, Wear OS `288702` ([Play-szövegek](play-release-notes/1.8.2.md)). A javítások kódja a `7f17db5` commiton zöld a GitHub Actionsben (futás `51626043288`, 1930 teszt, 0 hiba, 0 kihagyás). A készülékes próba még hátravan.

| # | Hiba | Javítás | Teszt | Készülékes próba |
| --- | --- | --- | --- | --- |
| 1 | A ⋮ menüből kész sorozat is „törölhető” volt: a mentés elutasította, a képernyő mégis törölte. | Kész sorozat törlése üzenettel elutasítva. Előbb a pipát kell kivenni. | `SetDeletionGuardRegressionTest` | Törlés kész és nem kész sorozatnál |
| 2 | Az utolsó sorozat is törölhető volt, utána a „+ sorozat” 5,5 kg × 20 értéket adott. | Legalább egy sorozat megmarad. | `SetDeletionGuardRegressionTest` | – |
| 3 | A mentett edzés UTC időt és napot mutatott (napló, fejlődés, rekordok, térkép, becsült 1RM, importálás). | Mindenhol a készülék helyi ideje. | `SavedHistoryDisplayRegressionTest` | Éjfél körüli edzés |
| 4 | Angol, német és román nézetben magyar maradt a rekordtípus és a „Kültéri aktivitás”. | A négy nyelv szerint jelenik meg. | `SavedHistoryDisplayRegressionTest` | – |
| 5 | 18 MB fölötti egészségnaplónál az egész mentés és az egészségadatos visszaállítás is meghiúsult. | A mentés a napló nélkül elkészül, és ezt kiírja. A visszaállítás a saját naplóról méretkorlát nélkül, táblamásolattal készít visszaállítási pontot. | `BackupImportValidationRegressionTest`, `BackupJsonMemoryRegressionTest` | Mentés és visszaállítás nagy naplóval |
| 6 | Saját cél nélkül a heti cél 15 edzés volt. | A profil heti edzésnapjai, profil nélkül 3. A mentett cél változatlan. | `WeeklyGoalDefaultRegressionTest` | – |
| 7 | Az órán a súly megerősítése vagy léptetése egy tizedesre kerekített (61,25 → 61,3). | A finomabb érték megmarad. A telefonos és órás napló két tizedest is mutat. | `WearRotaryEditor212Test`, `StudioWorkoutJournalDisplayTest` | Órán 61,25 kg módosítása |
| 8 | A törölt vagy újratervezett naptárbejegyzések „kihagyott”-ként jelentek meg az órán, és kiszoríthatták a későbbieket. | A törölt bejegyzés nem kerül az órára. | `WatchHomePayloadRegressionTest` | Naptár az órán törlés után |
| 9 | Az órás befejezési összegző kihagyta a lecserélt gyakorlat rögzített sorozatait. | A lecserélt gyakorlat sorozatai is beleszámítanak. | `WearWorkoutTest` | Gyakorlatcsere után befejezés |

A weboldal verziósora a `TrainPilot.io` repó azonos nevű ágán frissült (1.8.1 · 288600 · 288602).
