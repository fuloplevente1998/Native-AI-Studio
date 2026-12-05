#!/usr/bin/env bash
set -euo pipefail
sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is required}}"
build_tools="$sdk_root/build-tools/37.0.0"
mode="${1:-debug}"
case "$mode" in
    debug)
        out=exercise-video-test-apk
        source_apk=app/build/outputs/apk/debug/app-debug.apk
        file=TrainPilot-offline-videok-teszt.apk
        package=com.TrainPilot.com.preview
        ;;
    optimized)
        out=optimized-test-apk
        report_check_failure() {
            printf '::error title=Optimized APK verification failed::%s\n' "$check"
        }
        trap report_check_failure ERR
        check="R8 mapping was not generated"
        test -n "$(find app/build/outputs/mapping -name mapping.txt -size +0c -print -quit)"
        check="Gradle did not generate exactly one optimized APK"
        source_apk=$(python3 - <<'PY'
import json
from pathlib import Path

metadata, = Path('app/build/outputs/apk').rglob('output-metadata.json')
apk, = json.loads(metadata.read_text())['elements']
print(metadata.with_name(apk['outputFile']))
PY
        )
        file=TrainPilot-optimalizalt-teszt.apk
        package=com.TrainPilot.com.preview.optimized
        ;;
    *) exit 2 ;;
esac
mkdir -p "$out"
apk="$out/$file"
check="Could not copy APK at $source_apk"
cp "$source_apk" "$apk"
check="APK signature was not valid"
"$build_tools/apksigner" verify --print-certs "$apk" >"$out/signer.txt"
check="aapt2 could not read the APK"
"$build_tools/aapt2" dump badging "$apk" >"$out/apk-metadata.txt"
check="Expected package $package; $(sed -n '/^package: /p' "$out/apk-metadata.txt")"
grep -Fq "package: name='$package' " "$out/apk-metadata.txt"
git rev-parse HEAD >"$out/source-sha.txt"
(cd "$out" && sha256sum "$file" > SHA256SUMS)
size=$(stat -c '%s' "$apk")
if [[ "$mode" == optimized ]]; then
    if grep -q '^application-debuggable$' "$out/apk-metadata.txt"; then
        echo '::error::The optimized APK is marked debuggable'
        exit 1
    fi
    check="Unexpected app label: $(sed -n '/^application-label:/p' "$out/apk-metadata.txt")"
    grep -Fq "application-label:'TrainPilot Teszt'" "$out/apk-metadata.txt"
    check="No launchable activity was found"
    grep -q '^launchable-activity:' "$out/apk-metadata.txt"
    if (( size > 18000000 )); then
        echo "::error::Optimized APK exceeds 18 MB: $size bytes"
        exit 1
    fi
else
    grep -q '^application-debuggable$' "$out/apk-metadata.txt"
    cp "$out"/{apk-metadata.txt,signer.txt,SHA256SUMS} visual-preview/
fi
check="The packaged offline clips or posters did not match their source manifest"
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

if [[ "$mode" == optimized ]]; then
    apk_sha=$(cut -d' ' -f1 "$out/SHA256SUMS")
    cert_sha=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$out/signer.txt")
    check="Signer SHA-256 could not be read"
    test -n "$cert_sha"
    printf '::notice title=Verified optimized APK::%s bytes | %s | APK SHA-256 %s | signer SHA-256 %s | 140 offline clips verified\n' \
        "$size" "$package" "$apk_sha" "$cert_sha"
fi
