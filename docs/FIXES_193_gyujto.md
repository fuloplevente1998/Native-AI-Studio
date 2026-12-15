# FIXES 193 – gyűjtő (megjelenés, a #573 PR terve)

Állapot: TERV, kód még nincs. UI-változás előtt jóváhagyott mockup kell (AGENTS.md); a mockup kész lesz, és jóváhagyásra vár.

## Felhasználói észrevételek (a 1.7.11-test572 APK-ból, 2026-12-15)
1. Az ablakok/kártyák legyenek szélesebbek: az egységes alcímek és keretek tervezésekor az volt a cél, hogy olyan szélesek legyenek, mint a felső fő navigációs sáv; most két oldalt sok az üres hely.
2. A program-szerkesztő törlés gombja furcsán fest.
3. A − és + léptető gomb nem kapta meg a glow / fényes gombkeret designt (a FIXES 192-ben szándékosan az ovális forma maradt; az új kérés: az ovális marad, de a jelölt festék fényes peremét és izzását kapja).
4. Az óra/telefon kijelölés edzés közben (📱 | ⌚ váltó) is hasonló, kiemelt (jelölt festékes) dizájnt kapjon.
5. A Programok oldalon a lenyitott program körül szögletes, fehér keret látszik („mi az a szögletes fehér keret?”): a lap-szintű szakasz-keret és a szerkesztő beágyazott panelje kettős, éles sarkú keretet ad.

## Terv
- A: oldalmargók: a lapok tartalmi szélessége igazodjon a fejléc/nav sávhoz (közös `LocalContentHorizontalPadding`-szerű érték; előbb a Programok, Kezdőlap, Edzés lap), a kártyák belső kitöltése változatlan.
- B: törlés gomb: egységes, a Mégse/Mentés sorral azonos magasságú, lekerekített negatív (piros) csempe, azonos peremmel és ikonmérettel.
- C: `CapsuleStepperButton` a program-szerkesztőben: ovális alak, jelölt festék (üveg a téma színében, fényes perem, külső izzás); a naptár áthelyezés párbeszéd régi külsejű maradhat.
- D: `StudioWorkoutHandoverBar` (📱 | ⌚): a kijelölt oldal jelölt festéket kap (üveg, fényes perem, izzás, ✓ nem kell), a másik halk; „Óra nem elérhető” állapot változatlan logika.
- E: Programok lap szögletes fehér keret: kiderítendő a forrás (a szekció-keret és a beágyazott szerkesztő panel sarkai); a sarkok és a keret egyesítése egy lekerekített kerettel.
- Védett: a telefon–óra szinkron logikája nem változik, csak a megjelenés.
- Nyitott, külön kör: az átnéző ügynök javításai (GPS-kapcsoló összeomlás, testsúly-dialógus, éjfél-„ma” stb.), 1.7.12 verzióemelés.
