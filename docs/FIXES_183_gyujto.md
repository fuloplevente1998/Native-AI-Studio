# FIXES 183 – gyűjtő

- A. Naplózott edzés szerkesztése: az edzés- és a gyakorlat-visszajelzés is a közös térerő-sávos sort (`FeedbackLevelStrip`) használja a régi legördülő helyett. A kiválasztott szintre újra koppintva törlődik a válasz; a mentett kulcsok (és a „right”→„good” normalizálás) változatlanok.
- B. Napló-szerkesztő (jóváhagyott B mockup): az edzés- és a gyakorlat-visszajelzés alapból összecsukott egy sor (`FeedbackSummaryHeader`: mini sávok / ⚠️ + szintnév, „—” ha nincs válasz); koppintásra nyílik a teljes hatgombos sor. Mentett kulcsok változatlanok.
