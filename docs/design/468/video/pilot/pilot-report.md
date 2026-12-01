# #468 videós pilot – jelentés (P0-01 `t-bar-row`, 1/8)

Állapot: **B (Blender) jelölt technikailag elkészült, szakmai (edzői) és Android-elfogadás függőben. A (AI): BLOCKED.** Ez nem gyártási jóváhagyás; a további 7 pilot-ID a T-rúd döntése után indul.

## Eszközlánc (mért, ebben a környezetben)

MakeHuman CC0 alap (commit `a8bc2d54`) → `scripts/tp_character.py` (riggelt közös karakter, 163 csont) → `scripts/build_tbar_scene.py` (jelenet, IK, kulcskockák a `t-bar-row/spec.json` paramétereiből) → `scripts/qa_geometry.py` + `scripts/qa_biomech.py` (minden kocka) → Blender 4.3.2 Cycles CPU, 48 minta + OIDN, 784×576 PNG → FFmpeg 6.1.1 H.264 `yuv420p` CRF 23 MP4 + WebP poster → `scripts/qa_technical.sh` (§7 CLI kapu, CFR, kontaktlapok). Minden lépés parancssorból, determinisztikusan újrafuttatható.

## T-rúd – B jelölt eredménye

__RESULTS__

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
