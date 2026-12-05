#!/usr/bin/env bash
# Run only on an isolated GitHub-hosted emulator. No release signing or user data.
set -euo pipefail
out=visual-preview
mkdir -p "$out"
sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is required}}"
manager="$sdk_root/cmdline-tools/latest/bin/sdkmanager"
if [[ ! -x "$manager" ]]; then
    manager=$(find "$sdk_root/cmdline-tools" -type f -path '*/bin/sdkmanager' | sort -V | tail -n 1)
fi
test -x "$manager"
(
    set +o pipefail
    yes 2>/dev/null | "$manager" --sdk_root="$sdk_root" --install 'emulator' 'platform-tools' 'system-images;android-34;google_apis;x86_64'
)
# avdmanager and emulator must resolve the same AVD registry. The previous run
# installed the image successfully but emulator reported Unknown AVD name.
export ANDROID_USER_HOME="${RUNNER_TEMP:?Runner temp required}/trainpilot-android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd_name=trainpilot-preview
avd_dir="$ANDROID_AVD_HOME/$avd_name.avd"
export PATH="$sdk_root/platform-tools:$sdk_root/emulator:$PATH"
printf 'no\n' | "$(dirname "$manager")/avdmanager" create avd --force \
    --name "$avd_name" --path "$avd_dir" --package 'system-images;android-34;google_apis;x86_64' 2>&1 | tee "$out/avd-create.log"
# AVD registration is a real configuration prerequisite, not a boot result.
test -s "$avd_dir/config.ini"
test -s "$ANDROID_AVD_HOME/$avd_name.ini"
emulator -list-avds | tee "$out/avd-list.txt"
grep -Fxq "$avd_name" "$out/avd-list.txt"
test -e /dev/kvm
sudo chmod a+rw /dev/kvm
export ANDROID_SERIAL=emulator-5554
emulator -avd "$avd_name" -port 5554 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect >"$out/emulator.log" 2>&1 &
emulator_pid=$!
cleanup() {
    local rc=$?
    if (( rc != 0 )); then
        tail -n 80 "$out/emulator.log" >&2 || true
        adb devices -l >"$out/adb-devices.txt" 2>&1 || true
        timeout 10 adb logcat -d -t 500 >"$out/logcat.txt" 2>&1 || true
    fi
    kill "$emulator_pid" 2>/dev/null || true
}
trap cleanup EXIT
# Do not wait five minutes for an emulator that has already exited.
deadline=$((SECONDS + 300))
while :; do
    if ! kill -0 "$emulator_pid" 2>/dev/null; then
        echo "Emulator exited before Android finished booting" >&2
        exit 1
    fi
    if [[ "$(timeout 5 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then
        break
    fi
    if (( SECONDS >= deadline )); then
        echo "Android boot timed out" >&2
        exit 124
    fi
    sleep 2
done
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put system font_scale 1.0
for setting in window_animation_scale transition_animation_scale animator_duration_scale; do
    adb shell settings put global "$setting" 0
done

apk=app/build/outputs/apk/debug/app-debug.apk
test_apk=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
test -s "$apk" && test -s "$test_apk"
adb install -t "$apk"
adb install -t "$test_apk"
if [[ "${EXERCISE_VIDEO_TEST_APK:-false}" == true ]]; then
    package=com.TrainPilot.com.preview
    adb shell svc wifi disable
    adb shell svc data disable
    adb shell cmd connectivity airplane-mode enable
    test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
    adb shell am instrument -w -r -e class com.repforge.app.ExerciseVideoPreviewTest \
        "$package.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee "$out/instrumentation.txt"
    grep -Eq '^OK \(2 tests\)' "$out/instrumentation.txt"
    grep -q '^INSTRUMENTATION_CODE: -1' "$out/instrumentation.txt"
    for theme in normal liquid; do
        for suffix in '' '-fullscreen'; do
            name="exercise-video-$theme$suffix.png"
            adb exec-out run-as "$package" cat "files/visual-preview/$name" >"$out/$name"
            test -s "$out/$name"
        done
    done
    exit 0
fi
package=com.TrainPilot.com
adb shell am instrument -w -r -e class com.repforge.app.VisualPreviewTest \
    -e paletteId "$PALETTE_ID" -e language "$PREVIEW_LANGUAGE" \
    "$package.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee "$out/instrumentation.txt"
grep -Eq '^OK \(1 test\)' "$out/instrumentation.txt"
grep -q '^INSTRUMENTATION_CODE: -1' "$out/instrumentation.txt"

for state in compact-idle wide-idle large-idle tall-idle tall-active-fixture tall-rest-fixture tall-paused-fixture; do
    for prefix in host widget; do
        name="$prefix-$state.png"
        adb exec-out run-as "$package" cat "files/visual-preview/$name" >"$out/$name"
    done
done
adb exec-out run-as "$package" cat files/visual-preview/app-fresh-launch.png >"$out/app-fresh-launch.png"
export SOURCE_SHA="$(git rev-parse HEAD)"
export EMULATOR_API="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
export EMULATOR_FINGERPRINT="$(adb shell getprop ro.build.fingerprint | tr -d '\r')"
python3 - <<'PY'
import hashlib, json, os, struct, pathlib
root = pathlib.Path("visual-preview")
images = []
for path in sorted(root.glob("*.png")):
    raw = path.read_bytes()
    if len(raw) < 33 or raw[:8] != b"\x89PNG\r\n\x1a\n" or raw[12:16] != b"IHDR":
        raise SystemExit(f"Invalid PNG: {path.name}")
    width, height = struct.unpack(">II", raw[16:24])
    if not width or not height:
        raise SystemExit(f"Empty PNG: {path.name}")
    images.append(dict(file=path.name, width=width, height=height,
                       sha256=hashlib.sha256(raw).hexdigest()))
if len(images) != 15:
    raise SystemExit(f"Expected 15 screenshots, got {len(images)}")
meta = dict(source_sha=os.environ["SOURCE_SHA"], api=os.environ["EMULATOR_API"],
            fingerprint=os.environ["EMULATOR_FINGERPRINT"],
            screen_px="1080x2340", density_dpi=420, font_scale=1.0,
            palette_id=int(os.environ["PALETTE_ID"]), language=os.environ["PREVIEW_LANGUAGE"],
            widget_host="Debug Activity, actual Android RemoteViews; not a launcher binding",
            active_states="Synthetic fixtures, not a live workout or sensor measurement",
            app_screen="Fresh launch; onboarding or permission screen possible", images=images)
(root / "manifest.json").write_text(json.dumps(meta, indent=2) + "\n")
PY
