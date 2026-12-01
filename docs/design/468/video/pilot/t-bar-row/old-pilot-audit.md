# Régi T-rúd pilot (`../t-bar-row/`) – mért állapot és alkatrész-leltár

Az eredeti fájlok változatlanok (SHA-256: blend `8b1ffced…a02`, mp4 `4518c3c3…2d6`, webp `9127d517…1ce`).

**Mért (ffprobe, Blender 4.3.2):** MP4 H.264 yuv420p, 784×576, 24/1 fps CFR, 90 képkocka (dekódolva is 90), 3,750 s, 164 795 B. WebP 784×576. A `.blend` megnyitható (2 678 949 B; az átadó „üres bináris” megjegyzése lekérési hiba volt). Jelenet: Cycles, 7 minta, AgX, ortografikus kamera, 3 area-fény (320/450/140 W), világ „Stúdió”. Egyetlen összevont háló („T-rudas evezés”, 16 236 vertex: ember + rúd + tárcsa + fogantyú) 37 alakkulccsal (Basis + „Emelés 01–36”), `KeyAction` 1–91; nincs armatúra. Külön objektum: `Talplemez`, `Csapágybak` ×2, `Stúdiópadló`.

**Látvány (5 kocka):** stilizált karakter, rövid fogantyú a rúd tetején, a felső helyzetben a fej a tárcsánál. A visszaengedés az emelési pózok fordított sorrendje (a dokumentációval egyezik).

| Alkatrész | Döntés | Indok |
|---|---|---|
| Talplemez + 2 csapágybak (hátsó rögzítés) | **újrahasznosítva** | önálló, merev objektumok; az új jelenetben a hátsó csapra helyezve |
| Stúdiópadló, 3 area-fény, világ | **újrahasznosítva** | közös stúdió minden pilotgyakorlathoz (`scripts/tp_studio.py`) |
| Kamera | cserélve | ortografikus, a régi pózra keretezve; új: perspektív 3/4, hátsó csap és teljes rúd a képben |
| Rúd, tárcsa, fogantyú | cserélve | az emberrel egy hálóba sütve, nem merev test → nem garantálható a fix csap és a köríves tárcsa |
| Karakter | cserélve | stilizált, alakkulcsba sütött mozgás, nincs csontváz |
| 37 póz | csak mozgásvázlat | fordított lejátszás; az új jelenet saját fázis-kulcskockákat használ |
