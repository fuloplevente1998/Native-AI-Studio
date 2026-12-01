# #468 videós pilot – jelentés (P0-01 `t-bar-row`, 1/8)

Állapot: **B (Blender) jelölt technikailag elkészült, szakmai (edzői) és Android-elfogadás függőben. A (AI): BLOCKED.** Ez nem gyártási jóváhagyás; a további 7 pilot-ID a T-rúd döntése után indul.

## Eszközlánc (mért, ebben a környezetben)

MakeHuman CC0 alap (commit `a8bc2d54`) → `scripts/tp_character.py` (riggelt közös karakter, 163 csont) → `scripts/build_tbar_scene.py` (jelenet, IK, kulcskockák a `t-bar-row/spec.json` paramétereiből) → `scripts/qa_geometry.py` + `scripts/qa_biomech.py` (minden kocka) → Blender 4.3.2 Cycles CPU, 48 minta + OIDN, 784×576 PNG → FFmpeg 6.1.1 H.264 `yuv420p` CRF 23 MP4 + WebP poster → `scripts/qa_technical.sh` (§7 CLI kapu, CFR, kontaktlapok). Minden lépés parancssorból, determinisztikusan újrafuttatható.

## T-rúd – B jelölt eredménye

| Kapu | Eredmény | Bizonyíték |
|---|---|---|
| Q1 Forrás/változat | UNKNOWN (edzői) | landmine, hátsó csap, mellkastámasz nélkül, rúd a lábak között, V-fogantyú; külső klip nem lejátszható; ROM 0,15 m |
| Q2 Azonos edző | PASS (azonosság) | egy közös háló/rig; látvány stilizált (nyitott) |
| Q3 Biomechanika | UNKNOWN (edzői), előszűrés OK | törzs 26–28° stabil, térd 29°, könyök 17°→92°, nyak 18–19° (`qa-biomech.json`) |
| Q4 Kontaktus/pálya | **PASS** | kéz/talp célpont ≤0,1 mm, csap 0 mm, rúd/tárcsa méret 0%, egy körív, 0 áthatolás 108/108 kockán; legkisebb hézag: rúd 3,9 cm, tárcsa 3,6 cm (`qa-geometry.json`) |
| Q5 Geometria/kép | PASS (kozmetikai nyitott) | 9 kontaktlap + teljes felbontás; lépcsős ruha-/hajhatár |
| Q6 Idő/hurok | PASS | 4,5 s: 0,5 tartás + 1,25 húzás + 0,5 tartás + 2,0 visszaengedés + 0,25 tartás; varratmentes hurok |
| Q7 Technika | PASS; mobil BLOCKED | H.264 High, yuv420p, 784×576, 24 fps CFR, 108 kocka, 70 802 B, nincs hang; poster 8 260 B |

**Mért erőforrás (B1):** Cycles CPU 48 minta + OIDN: 1647 s / 108 kocka = 15,3 s/kocka; driver (12 minta) 601 s. Csúcs-RAM ~95 MB/folyamat. Kísérletek: 4 (3 geometriai/biomechanikai javítókör, ebből egy render 10/108-nál leállítva), lásd `attempts.tsv`.
**140-es nyers rendersáv (csak mért adat):** ~108 kocka/klip esetén ~15 100 kocka ≈ 64 óra CPU ezen a 4 vCPU-s gépen (párhuzamosítható; GPU-s gépen nem mértük). A művészi/beállítási munka nem lineáris: a T-rúd egyszeri alapozást (karakter, rig, QA) is tartalmazott; a családsablonokra épülő további ID-k egységideje a 2–8. pilotból mérendő.
**GitHub Actions render (mért, run 46648389297):** 24 minta, 6 párhuzamos darab (ubuntu-latest, 4 vCPU): faliidő 6 perc/klip (render 2,4–4,6 perc/darab), összesen 1163 runner-másodperc ≈ 10,8 s/kocka. Minőség a helyi 48 mintás klippel azonos (PSNR 49,3 dB). 140 klip × 6 darab, 20 párhuzamos job mellett becsülten ~2,5 óra faliidő, publikus repóban díjmentes percekkel. Indítás: `pilot/render-queue.json` módosítása ezen az ágon.
Kimenetek: `t-bar-row/blender/{scene.blend,clip.mp4,driver.mp4,poster.webp,qa-*.json,render*.log,SHA256SUMS}`.

## Mi nem igazolt (nem PASS)

- **Szakmai jóváhagyás:** nincs edzői felülvizsgálat; Claude QA csak előszűrés.
- **Külső referencia:** a YouTube-klip nem volt lejátszható → `viewed=NO`, `variant_match=UNKNOWN` (`reference-audit.tsv`).
- **Fotószerű egységes edző (Q2 végleges):** a karakter stilizált; a jogtiszta, fotószerű karakter hiánya a végleges látványt blokkolja.
- **Android/offline lejátszás:** fizikai eszköz nincs ebben a környezetben → `BLOCKED` (`mobile-check.md`).
- **A (AI) út:** nincs GPU → `BLOCKED` (`t-bar-row/ai/BLOCKED.md`); nincs szimulált eredmény.

## Nyitott döntések (felhasználó / edző)

1. **Mozgástartomány:** 15 cm kézemelés (könyök 17°→92°) a standard 10 kg-os (r = 0,165 m) tárcsával; a felső helyzetben a fogantyú ~12 cm-re a mellkas alsó részétől, a tárcsa 3,6 cm-re az álltól. Elfogadható-e, vagy javítási körben 5 kg-os (r = 0,115 m) tárcsa (~20 cm emelés, mért) legyen?
2. **Látvány:** stilizált közös karakter marad a 140-es sorozatban, vagy jogtiszta fotószerű karakter (licenc, forrás, költség) kell a gyártás előtt?
3. **AI-ág:** engedélyezett GPU-gép (≥24 GB VRAM, javasolt 80 GB) a Wan2.2-Animate összehasonlításhoz, vagy az AI-ág elhalasztása (B-only pilot)?
4. **Folytatás:** a fenti döntések után a 2–8. pilot-ID (seated-leg-curl, bench-press, arnold-press, plank, cycling, face-pull, one-arm-row) ugyanezzel a közös karakterrel és stúdióval.
