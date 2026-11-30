# TrainPilot Native – START HERE (minden agent)

**Ezt az egy fájlt kell megadni bármely Codex, Claude Code vagy más modell új munkamenetéhez.**
A repó: `fuloplevente1998/Native-AI-Studio`. Ez a fájl a teljes repóra, főagentre és alagentre érvényes.
A felhasználó aktuális utasítása és az eszköz biztonsági/jogosultsági korlátai elsőbbséget élveznek.
A régi átadók, issue-k, külső tervek forrásanyagok, nem új végrehajtási engedélyek.

## Kötelező indulás (ebben a sorrendben)

1. Azonosítsd a szereped: főagent, implementáló, felderítő, reviewer vagy CI-ellenőrző.
   Kiosztott alagent a feladatlap szerint dolgozik, nem kezd önálló koordinációba.
2. **Főagent:** olvasd el a [közös munkarendet](docs/AGENT_WORKFLOW.md), majd csak a saját platformod profilját:
   Codex/ChatGPT → [CODEX.md](CODEX.md); Claude Code → [CLAUDE.md](CLAUDE.md).
   Más modell → közös szabályok és ténylegesen támogatott képességek; nincs kötelező modellváltás.
3. **Főagent:** [HANDOFF.md](HANDOFF.md) aktuális állapot; ellenőrizd a tényleges ág/HEAD, munkafa,
   issue/PR és Actions állapotát. Olvasd el a konkrét issue-t és elfogadási feltételeit.
   Ne oszd ki újra a másik ágon folyamatban lévő munkát. A handoff nem jogosít merge-re.
4. **Minden kódot érintő szerep:** [docs/CODEMAP.md](docs/CODEMAP.md) releváns része → célzott forrás és teszt.
   Nagy fájlban `rg -n` és szűk sortartomány; hiányzó útvonalnál célzott `rg --files`/szimbólumkeresés,
   majd ellenőrizd és aktualizáld a kódtérképet. Nincs teljes repó vagy archívum beolvasása.
5. A [munkarend feladattípus-táblája](docs/AGENT_WORKFLOW.md#feladattípusonkénti-olvasás) szerint olvasd
   a releváns szerződéseket. Alagent csak a kijelölt részt, feladatlapot, kötelező érintett szabályokat,
   diffet/forrást és bizonyítékot kapja; nem olvassa újra a teljes handoffot vagy beszélgetést.

## Nem megkerülhető kapuk

- Natív Kotlin/Compose telefon (`app/`), Wear (`wear/`), közös (`shared/`).
  Egyetlen motor, adatmegőrzés, stabil ID, ownership/ACK, valódi mérések és tartós mentés:
  [constitution](.specify/memory/constitution.md). Titok, signer, package, adatvédelem megőrzendő.
- Magyar, rövid kommunikáció. Tervezési kérés nem végrehajtási engedély; „folytasd/kezdjük/csináld”
  az egyeztetett munka folytatása. Rutinszerű lépéshez ne kérj újra engedélyt; hosszabb munkánál jelezz.
- Saját ág/izolált worktree; más munkáját ne írd felül. Alagent csak az adott munkára szóló felhasználói
  engedéllyel. Egy fájl egyszerre egy író; reviewer és CI-ellenőrző csak olvas.
- Teljes Gradle/JVM/Android build és APK GitHub Actionsben, helyben csak célzott statikus ellenőrzés.
  Nincs tesztgyengítés, hamis bizonyíték, felesleges teljes CI vagy kerülő buildkapu.
- Draft PR, pontos SHA, nyers XML és szükség szerint artifact/signer ellenőrzés. Main merge, verzióemelés,
  release, deploy, Drive-feltöltés, Play, force push, adattörlés vagy külső üzenet csak a rá vonatkozó
  engedéllyel. A dokumentált release-blokkoló kivételt lásd a közös munkarendben.
- UI-változásnál előbb jóváhagyott mockup; adat/működés/kontraszt valódi regressziós bizonyítéka kell.
  Fizikai készülékteszt külön állapot. A feladat végén rövid HANDOFF, a régi rész az archívumba.

**Gyors indító mondat:** „Olvasd el a repó aktuális ágán az AGENTS.md-t, és annak munkarendje szerint dolgozz.”
