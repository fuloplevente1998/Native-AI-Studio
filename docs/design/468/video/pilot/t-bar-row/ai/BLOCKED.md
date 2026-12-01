# A (AI) jelölt – BLOCKED (t-bar-row)

Ok: a futtatókörnyezetben nincs GPU (nincs `nvidia-smi`, CUDA, PyTorch), 4 vCPU, 15,7 GiB RAM, ~25 GB szabad lemez.
A Wan2.2-Animate-14B (ComfyUI vagy hivatalos CLI) BF16-hoz tervezetten ~80 GB-os GPU-t, FP8/offloaddal is ≥24 GB-ot és ~100 GB tárhelyet igényel; ezek itt nem teljesülnek. Fizetős GPU-bérlés vagy felhős feltöltés felhasználói engedély nélkül tilos (CLAUDE-EXECUTION §6).

Nem történt: modellletöltés, workflow-futtatás, generálás. Nincs szimulált AI-eredmény.

Előkészítve: a B-ág kamera-azonos saját mozgásvideója (`../blender/driver.mp4`) és a karakter master képei (`../../shared/character-*.png`) – mindkettő saját, jogtiszta render, így AI-bemenetként jogilag felhasználható egy későbbi, engedélyezett GPU-futtatásnál. A karakter jelenleg stilizált; AI-próbához előbb a fotószerű master referenciát kell rögzíteni.

Feloldás: (1) engedélyezett GPU-gép (≥24 GB VRAM, javasolt 80 GB) vagy (2) felhasználói döntés az AI-ág elhalasztásáról.
