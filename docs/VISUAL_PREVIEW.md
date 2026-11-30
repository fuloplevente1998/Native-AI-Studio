# TrainPilot visual preview – emulator pilot (#477)

This is optional visual evidence, not the regression/release/signing gate.

## How to run

- Initial draft PR: the preview workflow runs for changes to its own pilot files on the same-repository `ci/visual-preview` branch. This bootstrap is needed because GitHub only offers manual dispatch after the workflow exists on the default branch.
- After approved integration: Actions → **TrainPilot visual preview (emulator)** → **Run workflow** → select a branch containing the preview harness, palette ID (default 9) and language (hu/en/de/ro).
- Download artifact `trainpilot-visual-preview-<run>-<attempt>`. A successful run contains exactly 15 PNGs, `manifest.json` (exact checkout SHA, emulator fingerprint/API, dimensions, palette/language and PNG SHA-256), source SHA and instrumentation log. Failed runs may contain diagnostics only; never treat those as a successful preview.
- No APK is published. Only a debug APK and instrumentation APK are built/installed on the isolated GitHub runner.

## What the pictures mean

- `widget-*`: pixels cropped from a genuine emulator screenshot; `host-*`: full screen of the debug test Activity containing the same RemoteViews. The four idle sizes are 110×52, 200×60, 300×120 and 180×156 dp. Tall active/rest/paused pictures use explicit synthetic fixtures to exercise the real renderer and Chronometer. This is not a recorded workout or sensor measurement.
- `app-fresh-launch.png`: actual app launch on a clean emulator; onboarding or permission screen may appear. Palette/language inputs are for the widget preview only, not app settings.
- Android API 34 Google APIs x86_64, 1080×2340 px, 420 dpi, font scale 1.0; the test uses real Android pixels, not Robolectric or an AI mockup.
- Test host is **not** an AppWidgetManager binding or Samsung One UI launcher. Real launcher placement, touch routing, resizing, background refresh, device-specific appearance, and live workout integration require separate tests. Wear OS is not included in this pilot.

## Security / scope

Read-only workflow permissions, no release secrets or persistent signer, no Health Connect/Samsung/Drive account, no existing data. The debug Activity is not exported and is absent from release APKs. The established CI and signing workflow remain unchanged.
