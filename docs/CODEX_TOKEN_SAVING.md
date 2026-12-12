# Codex tokentakarékos beállítás

A szabályok a [CODEX.md](../CODEX.md) „Tokentakarékos alapbeállítás” szakaszában vannak. Itt a felhasználói
szintű beállítás mintája. A kulcsnevek változhatnak, ellenőrizd a Codex aktuális dokumentációját.

## Minta `~/.codex/config.toml`

```toml
model_reasoning_effort = "medium"
model_reasoning_summary = "none"
model_verbosity = "low"
project_doc_max_bytes = 16384

# Használat: `codex --profile olcso` vagy `codex --profile melyen`
[profiles.olcso]
model_reasoning_effort = "low"

[profiles.melyen]
model_reasoning_effort = "high"   # a CODEX.md szerinti felső határ
```

## Mi viszi a tokeneket

1. Nagy fájlok teljes beolvasása (CODEMAP ~42 KB, AGENT_WORKFLOW ~20 KB).
2. Hosszú munkamenet, ahol minden kör újraküldi az előzményt.
3. Magas effort egyszerű feladatnál.
4. Hosszú válaszok és teljes teszt- vagy build-kimenet.

## Célzott olvasás

```bash
rg -n "TrainStop|ownership" app shared wear | head -20
sed -n '120,200p' docs/CODEMAP.md
```
