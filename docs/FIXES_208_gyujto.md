# FIXES 208 – az óra app nem nyílt meg edzésindításkor

Felhasználói jelzés (1.7.15, 288100): „Az óra app nem indul, sem gyors edzésnél, sem tervezett edzésnél, sem a másik
napi edzés indításánál.”

## Ok (kódból, készüléken nem bizonyított)
- A FIXES 206 megnyitás csak akkor küldte az órára az indítást, ha a telefon ablaka épp fókuszban volt
  (`activity.hasWindowFocus()`). Indításkor egy záródó lap/párbeszéd vagy rövid fókuszváltás ezt elveheti.
- Hiba esetén a megnyitást egyetlen próbálkozás után csendben kihagyta, és a háttérüzenet futott: az óra
  (erőedzésnél) a háttérben mért, de az app nem nyílt meg.

## Javítás
- A megnyitás kb. 3 mp-ig újrapróbálkozik (4×, 1 mp szünet), mielőtt a háttérüzenetre vált; leáll, ha közben az
  óra már mér, vagy az edzés már nem kéri.
- Edzésindításnál a saját lap/párbeszéd fókusza nem akadály: elég, ha a TrainPilot az előtérben, aktív (RESUMED)
  állapotban van. Más app vagy rendszerablak felett továbbra sem nyit.
- A gazdaváltás (VmWatch) és a kézi gomb a régi, szigorú fókuszszabályt tartja.
- Ownership/epoch/ACK/tombstone/snapshot-elfogadás és az óra oldali kód nem változott.

## Teszt
- `Fixes208WatchOpenRetryTest` + a változatlan `Fixes206WatchOpenOnStartTest`.
- Készüléken NEM ellenőrzött. Ha továbbra sem nyílik meg: az órán a Play-szolgáltatás távoli indítása
  (alvó kijelző) a következő gyanú – ehhez készülékes naplóra lesz szükség.
