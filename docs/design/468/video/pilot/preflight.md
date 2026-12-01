# Pilot előellenőrzés (P0-01 t-bar-row)

Dátum: 2026-12-01 (UTC). Munkaág: `claude/trainpilot-native-handoff-g28fst` (worktree), alap: #471 `design/468-exercise-stills` HEAD `d2d2b1d8ca40aec19b88c554d25453b3ef067011` (a CLAUDE-EXECUTION.md-ben rögzített `307d3fcb` után 3 újabb commit: still-javítások, VISUAL_REVIEW.md, terv+TSV; ID-k nem változtak). #471 nyitott draft, base `2d8d9153`.

| Kapu | Eredmény |
|---|---|
| Leltárkapu (§3 python) | `PASS: 140/140 unique IDs, all 5 source columns, 8 ordered pilot IDs` |
| `inventory.py` | 140 sor; `inventory.py t-bar-row` célzott leírás rendben |
| TSV SHA-256 | `56a89db2…09e4` – egyezik a CLAUDE-EXECUTION.md értékével (átadáskor) |
| Blender | nem volt telepítve → hivatalos 4.3.2 Linux x64, `download.blender.org`, SHA-256 `4da1c956…92e6` OK (`blender-4.3.2.sha256`), `/home/user/tools` (nem git) |
| FFmpeg | 6.1.1 (Ubuntu), `libx264` és `libwebp` elérhető |
| GPU | nincs (`nvidia-smi` nincs, CUDA/PyTorch nincs) |
| CPU / RAM / lemez | 4 vCPU, 15,7 GiB RAM, ~25 GB szabad |
| Renderelő | Cycles CPU + beépített OIDN; EEVEE/Workbench háttérben GPU nélkül nem próbált (nem szükséges) |
| AI-út (Wan2.2-Animate-14B / ComfyUI) | **BLOCKED**: nincs GPU; a modell ≥24–80 GB VRAM-ot és ~100 GB tárhelyet igényel; fizetős GPU-bérlés/feltöltés engedély nélkül tilos |
| Külső referencia | csak metaadat (oEmbed) ellenőrizhető; videó lejátszására ebben a környezetben nincs mód |
