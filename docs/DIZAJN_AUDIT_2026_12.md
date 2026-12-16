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

---

# Liquid Glass – Smaragd, keszuleken (2026-12-16, 36 kepernyokep, 1.7.13-test583)

Ezek nem renderek, hanem valodi keszulekrol kuldott kepek, igy a JVM-en nem rajzolhato Liquid
kepernyokre is van bizonyitek.

## L1. Vilagos (feher) feluletek a sotet Liquid temaban

A legfeltunobb temahiba: nehany elem nem a palettat hasznalja, hanem a rendszer vagy egy rogzitett
vilagos szint.

| hely | mit latni |
| --- | --- |
| ~~„Elveted a modositasokat?” parbeszed~~ | **Helyesbites:** a panel a paletta sotet felulete (`#1B4539`), nem vilagos; a lelet teves volt, nincs teendo |
| „Edzes beallitasai” → „Elonezet” gomb | feher kitoltes, sotet felirat, mellette a „Megse” csak szoveg |
| kapcsolok kikapcsolt allapota (Csak Wi-Fi-n, Kozvetlen szinkron) | feher sin, szurke gomb |
| „Uveghatas” csuszka | feher sav, a fogantyu a kartya szelen levagva |
| „i” informacio ikon a mentesnel | tomor feher kor |
| fotonezo elore/vissza gombjai | tomor fekete korok |

## L2. Tartalom becsuszik a rogzitett savok ala

- Programok: az utolso sor („Otthoni gyors”) a „+ Uj program” sav alatt vagodik el.
- Nyitott program: a „• 2 edzesnap” sor a „Tovabbi programok” fejlec alatt latszik felbevagva.
- Edzes kozben: a „+ Uj sorozat” gombot takarja az also gombsav, folotte egy teljes szelessegu,
  eros feher vonal.
- Privat fotogaleria: az utolso sor a „Foto hozzaadasa” sav alatt.
- Adatvedelmi tajekoztato: a szoveg mondat kozben vagodik el a „Bezaras” gomb alatt.
- „Edzesek ujratervezese”: a „Terv frissitese” gomb a kepernyo alja ala log.

## L3. Szotores a sorozatsorban

Az „Edzes szerkesztese” ablakban a sorszam-oszlop annyira keskeny, hogy a „sorozat” szo harom sorba
torik: „1. / soro / zat”. Minden sorozatsornal.

## L4. A piros „Video” gomb

Programlistaban, edzes kozben es a naplo reszleteinel is a rogzitett piros (`0xFFE53935`) gomb
ismetlodik – smaragd teman ez a legerosebb szinfolt a kepernyon, soronkent egy.

## L5. Sarok-sugarak egy kepernyon belul

A naptaron a napcellak kis sugaru lekerekitett negyzetek, a beallitasok sorai es a gombok viszont
teljes pirulak. A „Milyen volt a gyakorlat?” ertekelo csempek is szogletesebbek a tobbi gombnal,
es a hatodik csempe mas hattert kap, mint az elso ot.

## L6. Sorok vonallal, nem kartyaval

Nemcsak a gyakorlatkonyvtarban: „Tovabbi programok”, Coach napi javaslat, Naplo lista, adatvedelmi
kapcsolok, fotogaleria – mindenhol hajszalvonal valasztja el a sorokat.

## L7. Egyeb

- Levagott feliratok keszuleken is: „Galaxy Watch7 (…”, „Kaloria / pulz…”, „2 kezisulyzo + tama…”,
  „A legtobb sorozatterhelest ez az izomcso…”.
- A Fejlodes csempein a szam utan ott marad egy „–” („14 –”, „44 –”, „740,5 kg –”).
- Szines emoji keveredik a vonalas ikonokkal: futo, sziv, naptarlap.
- A kulteri terkep folott a „Terkep: App temaja” pirula a jobb szelig er.
- A naplo honaplepteto ket kerek gombja dombornyomottnak latszik, elter minden mas gombtol.

---

## Allapot – FIXES 198 (`claude/dizajn-javitas-1`)

Jovahagyott mockup alapjan javitva: L1 Elonezet-tipusu feher gombok (12 hely uveg elsodleges gombra),
kikapcsolt kapcsolo (halvany, kicsi gomb Liquid-on, paletta-szinek lapos teman), L2 edzes-dokk feher
vonala (csak lapos teman), „Folytatom” fedi a dokkot, adatvedelmi szoveg elhalvanyul a Bezaras folott,
L3 sorozat-cimke (suru sorban csak „1.”), L5 naptarcella 14 dp + kozepre igazitott jelveny, 2./L6
konyvtar kartyas sorok vonal nelkul, 5./L7 ketsoros alcim, „Galaxy Watch7”, „Kaloria/pulzus”, „–” a
Fejlodes csempein, szines emoji → vonalas ikon (futo/seta/bicikli/gorkori/tura, sziv, naptar, figyelmeztetes).

Nem keszult: L4 piros Video gomb (felhasznaloi dontes: marad), 1. sugar-skala, 3. tobbi bedrotozott szin,
4. nagy betumeret, L2 tobbi pontja (Programok vege – FIXES 195 mar jo; Terv frissitese – gorgetheto;
programfejlec/galeria – a #585 szabaly szerint a tartalom az uveg ala csuszik), L1 csuszka/„i”/fotonezo,
L7 terkep-pirula es naplo honaplepteto.
