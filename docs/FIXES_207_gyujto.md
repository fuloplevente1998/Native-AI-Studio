# FIXES 207 – élő óraadat kikapcsolt órakijelzőnél

Felhasználói jelzés: „Amikor az órás javítás történt, szuper volt minden, azóta nem tudom mi változott, de most ha az
órán a kijelző elfeketedik, akkor a telefonos edzés app adatra vár; ha a kijelző felold, akkor az óra mér. A mérés a
háttérben folyik, csak zavaró.”

## Ok
- A Health Services kikapcsolt kijelzőnél kötegelve (késve) adja ki a pulzusmintákat.
- FIXES 185/A (1.7.8) csak a telefonról háttérben indított mérésnél kért 5 mp-es pulzus-kötegelést
  (`HEART_RATE_5_SECONDS`), és az első új minta (max. 90 s) után visszakapcsolt alapra → utána sötét kijelzőnél
  ismét késés. A látható (óra appból vagy a FIXES 206 megnyitásával) indított mérés egyáltalán nem kérte.

## Javítás
- `wearLiveBatchingWanted(modeSupported)`: minden mérés a teljes időtartamra kéri az 5 mp-es pulzus-kötegelést,
  ha az óra `supportedBatchingModeOverrides` listájában szerepel. Az override az edzés végével magától megszűnik.
- Az egyszeri ablak (`WearStartBatchingBoost`), a visszakapcsolás (`overrideBatchingModesForActiveExerciseAsync(emptySet())`)
  és régi tesztje (`WearStartBatchingBoostTest`, 10 teszt) törölve; helyette `WearLiveBatchingTest` (3 teszt).
- Szinkron-, ownership-, epoch-, ACK-logika és a telefon kódja nem változott.

## Korlát
- Ha az óra nem kínálja a módot (régebbi Wear OS), a kötegelés marad; ezt csak készüléken lehet látni.
- Akkumulátor: az óra edzés közben 5 mp-enként ad pulzust kikapcsolt kijelzővel is; mérendő hosszú edzésen.
- Készüléken NEM ellenőrzött.
