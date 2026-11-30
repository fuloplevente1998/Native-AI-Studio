---
name: trainpilot-video-plan
description: A TrainPilot #468 teljes gyakorlatvideó-katalógusának megtervezése stabil azonosítókkal, újrahasználható Blender-jelenetekkel és kis kontextussal.
disable-model-invocation: true
---

Olvasd el a [videós átadót](../../../docs/design/468/video/ATADO.md), az AGENTS.md idevágó részeit és a HANDOFF.md #468 szakaszát. A draft PR #471 az alap.

A tömör leltárt helyben állítsd elő a `python3 docs/design/468/video/inventory.py` paranccsal. Teljes leírást ugyanazzal a paranccsal, az érintett ID-k megadásával kérj. Képet és videóképkockát csak az éppen vizsgált mozgáshoz nyiss meg.

Készíts egyetlen tervfájlt a közös mozgássablonokkal és egy géppel ellenőrizhető táblát, soronként egy katalógus-ID-val. A Blenderes és az AI-videós utat az átadó elfogadási feltételei szerint értékeld, külön figyelve az edző azonosságára, a teljes mozdulat helyességére és az eszközpályára. A chatben a döntéseket, a lefedettséget és a nyitott kérdéseket foglald össze. Ezt a futást tervezési szakaszként kezeld.
