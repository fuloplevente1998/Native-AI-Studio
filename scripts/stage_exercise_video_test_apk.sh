#!/usr/bin/env bash
set -euo pipefail
sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is required}}"
build_tools="$sdk_root/build-tools/37.0.0"
out=exercise-video-test-apk
mkdir -p "$out"
apk="$out/TrainPilot-offline-videok-teszt.apk"
cp app/build/outputs/apk/debug/app-debug.apk "$apk"
"$build_tools/apksigner" verify --print-certs "$apk" >"$out/signer.txt"
"$build_tools/aapt2" dump badging "$apk" >"$out/apk-metadata.txt"
grep -q "^package: name='com.TrainPilot.com.preview' " "$out/apk-metadata.txt"
grep -q '^application-debuggable$' "$out/apk-metadata.txt"
git rev-parse HEAD >"$out/source-sha.txt"
(cd "$out" && sha256sum TrainPilot-offline-videok-teszt.apk > SHA256SUMS)
cp "$out"/{apk-metadata.txt,signer.txt,SHA256SUMS} visual-preview/
python3 - "$apk" <<'PY'
import hashlib
import json
import pathlib
import sys
import zipfile

manifest = json.loads(pathlib.Path('docs/design/468/manifest.json').read_text(encoding='utf-8'))
expected = {
    'assets/' + item['asset']: item
    for exercise in manifest['exercises'].values()
    for item in (exercise['offlineVideo']['clip'], exercise['offlineVideo']['poster'])
}
with zipfile.ZipFile(sys.argv[1]) as apk:
    actual = [name for name in apk.namelist() if name.startswith('assets/exercise-videos/') and not name.endswith('/')]
    assert len(actual) == len(expected) == 280 and set(actual) == set(expected)
    for name, item in expected.items():
        info = apk.getinfo(name)
        assert info.file_size == item['bytes'], name
        assert hashlib.sha256(apk.read(info)).hexdigest() == item['sha256'], name
        if name.endswith('.mp4'):
            assert info.compress_type == zipfile.ZIP_STORED, name
print('APK assets: 140 uncompressed MP4 clips and 140 WebP posters verified by SHA-256.')
PY
