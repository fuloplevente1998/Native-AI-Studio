# FIXES 183 – gyűjtő

- A. Naplózott edzés szerkesztése: az edzés- és a gyakorlat-visszajelzés is a közös térerő-sávos sort (`FeedbackLevelStrip`) használja a régi legördülő helyett. A kiválasztott szintre újra koppintva törlődik a válasz; a mentett kulcsok (és a „right”→„good” normalizálás) változatlanok.
- B. Napló-szerkesztő (jóváhagyott B mockup): az edzés- és a gyakorlat-visszajelzés alapból összecsukott egy sor (`FeedbackSummaryHeader`: mini sávok / ⚠️ + szintnév, „—” ha nincs válasz); koppintásra nyílik a teljes hatgombos sor. Mentett kulcsok változatlanok.
- C. Edzés közbeni gyakorlat-visszajelzés: szint koppintása után a párbeszéd 3 mp türelmi idő után magától továbblép (a gomb „Tovább · 3” számlálót mutat); másik szintre koppintás újraindítja, jegyzet írása vagy a válasz törlése megszakítja, a „Tovább” azonnal lép egyszer. A válasz az edzés végén és utólag is módosítható. Tesztek: `StudioActiveFeedbackRegressionTest` (3 új, a régiek változatlanok).
