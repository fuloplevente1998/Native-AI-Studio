# P0-01 `t-bar-row` – AI-jelölt (A2: ChatGPT / Sora) feladat az agentnek

Cél: ugyanannak a T-rudas evezésnek AI-generált változata, hogy a B (Blender) jelölttel (`../blender/clip.mp4`) azonos QA-val összevethető legyen. Ez **nem** gyártási jóváhagyás. A Wan2.2-Animate út (A1) itt BLOCKED (`BLOCKED.md`); ez egy külön, felhasználó által futtatott A2 út.

## Bemenet

- Referenciakép (saját, generált still, nem YouTube-anyag): `docs/design/468/stills/t-bar-row.webp`.
- Külső videót (YouTube, `demo.source`) **ne** adj a modellnek bemenetként.
- Ne használj valós személyt, logót, márkanevet.

## Prompt (angolul, változatlanul)

```
Photorealistic fitness instruction video, 5 seconds, 24 fps, landscape, locked-off camera (no camera movement), 3/4 side view from slightly in front, neutral dark-teal studio background, soft even lighting.
One adult male personal trainer (short dark hair, dark teal plain T-shirt, dark grey shorts, grey sneakers, no logos or text) performs exactly ONE slow, controlled landmine T-bar row:
- A single straight barbell is anchored to a floor-mounted pivot BEHIND him; the bar runs between his feet and legs, forward to one plate in front of him.
- Feet shoulder-width, knees slightly bent, hips hinged, back flat, torso at about 30–45° above horizontal, neck neutral. The torso stays completely still (no swinging).
- Both hands hold a V-shaped close-grip handle hooked under the bar just behind the plate, neutral grip, palms facing each other.
- Start with arms extended, pull the handle toward the lower chest by driving the elbows back close to the body and squeezing the shoulder blades, pause briefly, then lower slowly back to full arm extension.
The pivot end of the bar stays fixed on the floor; the bar stays straight and rigid; the plate moves on a smooth arc; both hands never let go of the handle; nothing passes through the body.
No extra people, no text, no watermark, no music.
```

## Kísérletek

- Legfeljebb 3 generálás (első + 2 javítás). Minden kísérletnél rögzítsd: dátum, felület (ChatGPT / Sora), modell vagy verzió neve, ha látszik, beállítások (hossz, arány, felbontás), referenciakép használata (igen/nem), a prompt esetleges eltérése.
- Ne válogass: a sikertelen kísérlet is kerüljön be, a QA-hoz minden kimenet kell.

## Kimenet a branchre (`claude/trainpilot-native-handoff-g28fst`, PR #481)

Ide tedd, ebbe a mappába (`docs/design/468/video/pilot/t-bar-row/ai/`):

| Fájl | Tartalom |
|---|---|
| `sora-attempt-1.mp4` (… `-2`, `-3`) | a letöltött eredeti videó, újrakódolás nélkül |
| `input-manifest.json` | kísérletenként: dátum, felület, modell, beállítások, prompt, referenciakép (útvonal + SHA-256), kimenet SHA-256, vízjel van/nincs, a felhasználási feltételek linkje és a kereskedelmi felhasználásra vonatkozó megállapítás |
| `NOTES.md` | rövid megjegyzés: mi volt rossz (kéz, rúd, tárcsa, technika, arc), ha látszott |

Commit üzenet: `#468 P0-01 t-bar-row: Sora-kísérletek (A2) [skip ci]`. Ne módosíts más fájlt, ne merge-elj, ne nyiss új PR-t.

## Ezután (Claude Code végzi)

Egységes kódolás (`clip.mp4` 784×576, 24 fps CFR, aránytartó, nyújtás nélkül), majd ugyanaz a QA, mint a B-n: Q1 változat és ROM, Q2 azonos edző, Q3 testtartás és tempó, Q4 kontaktus és pálya (fix csap, merev rúd, folyamatos fogás, nincs áthatolás), Q5 képkockánkénti torzulás, Q6 hurok, Q7 technika. Eredmény: `../qa-ai.json` és `../../comparison.tsv`.

## Nyitott kérdések

- Vízjel és kereskedelmi felhasználás: a felület feltételei szerint ellenőrizendő a generálás előtt.
- A 140-es sorozathoz kell egy rögzített, közös edzőreferencia. Egy klip ezt nem bizonyítja.

## A3: Seedance (alternatíva, ugyanezzel a feladattal)

Ugyanaz a prompt, referenciakép, kísérletszám és tiltás, mint fent. Kép → videó módot használj a `t-bar-row.webp` képpel, rögzített kamerával, ~5 s, 24 fps, fekvő formátum.

- Fájlnevek: `seedance-attempt-1.mp4` (… `-2`, `-3`), az eredeti letöltés újrakódolás nélkül.
- Az `input-manifest.json`-ban külön bejegyzés: felület (pl. Dreamina / CapCut / BytePlus API), modellverzió, beállítások, vízjel, felhasználási feltételek linkje és a kereskedelmi felhasználásra vonatkozó megállapítás.
- Commit üzenet: `#468 P0-01 t-bar-row: Seedance-kísérletek (A3) [skip ci]`.
