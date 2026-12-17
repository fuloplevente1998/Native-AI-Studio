# FIXES 206 – óra app megnyitása edzésindításkor

Felhasználói kérés: „Amikor a telefonon elindítom az edzést, az órás TrainPilot kapjon egy triggert és nyíljon meg –
az első trigger után már rendesen mér.”

## Előtte
- Indításkor a telefon először háttérüzenetet küldött az órának (`WearMeasurementRequest351`), és csak akkor nyitotta
  meg az óra appot (`startWatchMeasurementRemotely`), ha az óra `foregroundRequired`-et jelzett, vagy 5 mp alatt nem jött
  futó mérés visszaigazolás.

## Most
- Egy edzés első indításakor (nincs még friss mérési visszaigazolás erre az edzésre) a telefon azonnal megnyitja a
  TrainPilotot az órán ugyanazzal az ellenőrzött úttal (egyetlen, elérhető óra; a telefon marad az edzés gazdája;
  `stillRequested`). Az óra app előtérben indítja a mérést.
- Siker = az óra futó mérést jelez (`confirmsRunningRequest`), nem maga a megnyitás. 15 mp után a régi kézi üzenet.
- Ha a megnyitás nem sikerül (pl. a telefon képernyője közben eltűnt), a régi háttérüzenetes út fut tovább.
- Szünet utáni folytatásnál (az óra már mér / szüneteltet / indul) nincs új megnyitás: a háttérüzenet folytatja.
- Ownership/epoch/ACK/tombstone/snapshot-elfogadás nem változott; az óra oldali kód sem.

## Teszt
- `Fixes206WatchOpenOnStartTest`: döntés (`watchAppOpensFirst`), sorrend (megnyitás a háttérüzenet előtt), ugyanaz az
  ellenőrzött távoli indítás, siker csak visszaigazolással, a régi út megmaradt.
- Készüléken NEM ellenőrzött (óra kijelző felébresztése, megnyitás alvó órán).
