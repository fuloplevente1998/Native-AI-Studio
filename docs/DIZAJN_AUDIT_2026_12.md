# Dizájn audit – 2026-12-16 (1.7.13 + FIXES 197)

Forrás: a CI képernyőkatalógus 81 renderje (4 nyelv × 1,0/1,3/1,6 betűméret × lapos/Liquid), a Programok
oldal világos (paletta 25) rendere, és célzott forráskeresés. Minden lelet mért vagy képen látható, nem tipp.

## 1. Nincs sarok-sugár skála (a „hol íves, hol szögletes” érzés oka)

A fő UI-ban kilenc különböző sugár él egymás mellett:

| sugár | előfordulás |
| --- | --- |
| 12 dp | 203 |
| 14 dp | 148 |
| 18 dp | 108 |
| 10 dp | 103 |
| 16 dp | 90 |
| 20 dp | 58 |
| 22 dp | 26 |
| 24 dp | 18 |
| 26 dp | 4 |

Javaslat: három token – **gomb/csempe 18 dp**, **kártya 22 dp**, **ablak/panel 26 dp** –, és minden más
sugár ezekre álljon rá. A 4–8 dp-s értékek maradjanak, de csak diagram- és haladássávon (ott ma is azok).

## 2. Gyakorlatkönyvtár: szögletes, teljes szélességű sorok

A `library` renderen a sorok él-az-élhez érnek, hajszálvonallal elválasztva, kártyasugár nélkül – az app
minden más listája lekerekített kártyákat használ. A lista/rács kapcsoló két ikonja közül csak az egyik kap
kitöltött hátteret. Javaslat: ugyanaz a kártyás lista, mint a Programok oldalon, és mindkét kapcsoló-ikon
kapjon azonos állapotjelölést.

## 3. Paletta-független, bedrótozott színek

| hely | szín | gond |
| --- | --- | --- |
| `ExerciseVideoButton` | `0xFFE53935` | ugyanaz a piros minden témán; világos rózsaszín témán kiabál |
| `PersonalPlannerModal` (8 db) | `0xFFFF6E6E`, `0xFF7A1B28` | sötét témára hangolt értékek, világos palettán gyenge |
| `IntegrationBadges` (5 db) | `0xFF334155`, `0xFF0EA5E9`… | márkaszínek, de nincs világos variánsuk |
| `WorkoutEditorAppearance` (6 db) | RPE-skála színei | szemantikus, de nem megy át a `readableThemeSemantic` szűrőn |

Javaslat: a YouTube-piros maradjon a tényleges YouTube-gombon, az appon belüli videógomb a paletta
`danger`/`primary` árnyalatát kapja; a többi menjen át a meglévő `readableThemeSemantic()` függvényen.

## 4. Nagy betűméret (1,6×) töréspontok

A `exercise-detail-hu-x16` renderen:

- az izomterhelés sorban a „100 %” két sorba törik,
- a „Terhelés, nem fáradtság · Részletek” sor a képernyő két széléig fut, nincs oldalmargója,
- a jelmagyarázat („Kisebb / Közepes / Nagyobb”) szintén a széleket éri.

## 5. Levágott feliratok normál betűmérettel is

A könyvtár sorainak alcíme már 1,0× betűméretnél elfogy: „1 kézisúlyzó + táma…”, „Kar • Bicepsz • 2 kézisúl…”.
Javaslat: két sor engedélyezése vagy rövidebb, ikonos felszerelés-jelölés.

## 6. Amit nem tudok képen ellenőrizni

Nyolc Liquid képernyő (könyvtár, csere-könyvtár, négy nyelven) AGSL shader miatt nem rajzolható JVM-en.
Ezeket csak készüléken lehet átnézni; a fehér gombra vonatkozó észrevétel is ilyen képernyőn lehet.

## Sorrend javaslat

1. Sarok-sugár skála (1) – ez húzza helyre a „szögletes” érzetet, kis kockázat, sok hely.
2. Könyvtár kártyás lista (2) + levágott alcímek (5).
3. Bedrótozott színek paletta-hűvé tétele (3).
4. Nagy betűméret töréspontok (4).
