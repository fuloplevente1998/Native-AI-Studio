#!/usr/bin/env bash
# Wear OS visual preview on an isolated GitHub-hosted emulator. Debug APK only; no release signing,
# no user data. Derived from run_visual_preview.sh (the phone script stays unchanged).
set -euo pipefail
out=wear-visual-preview/emulator
mkdir -p "$out"
sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is required}}"
manager="$sdk_root/cmdline-tools/latest/bin/sdkmanager"
if [[ ! -x "$manager" ]]; then
    manager=$(find "$sdk_root/cmdline-tools" -type f -path '*/bin/sdkmanager' | sort -V | tail -n 1)
fi
test -x "$manager"
accept() (
    set +o pipefail
    yes 2>/dev/null | "$manager" --sdk_root="$sdk_root" "$@"
)
accept --install 'emulator' 'platform-tools' | tail -n 5
# Wear OS round images, newest first. The first that really installs is used (logged in the manifest).
candidates=('system-images;android-34;android-wear;x86_64' 'system-images;android-33;android-wear;x86_64'
    'system-images;android-30;android-wear;x86')
image=""
for candidate in "${candidates[@]}"; do
    if accept --install "$candidate" >"$out/sdk-image.log" 2>&1 && [[ -d "$sdk_root/$(tr ';' '/' <<<"$candidate")" ]]; then
        image="$candidate"; break
    fi
    echo "Wear system image unavailable: $candidate" | tee -a "$out/sdk-image-missing.txt"
done
if [[ -z "$image" ]]; then
    echo "No Wear OS system image could be installed" >&2
    exit 2
fi
echo "$image" >"$out/system-image.txt"

export ANDROID_USER_HOME="${RUNNER_TEMP:?Runner temp required}/trainpilot-wear-android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd_name=trainpilot-wear-preview
avd_dir="$ANDROID_AVD_HOME/$avd_name.avd"
export PATH="$sdk_root/platform-tools:$sdk_root/emulator:$PATH"
avdmanager="$(dirname "$manager")/avdmanager"
# Large round Wear profile (454 px class) when this avdmanager knows it; otherwise a generic AVD
# patched to a 454x454 round screen below.
if ! printf 'no\n' | "$avdmanager" create avd --force --name "$avd_name" --path "$avd_dir" \
        --package "$image" --device wearos_large_round >"$out/avd-create.log" 2>&1; then
    echo "wearos_large_round profile unavailable; using a generic AVD" | tee -a "$out/avd-create.log"
    printf 'no\n' | "$avdmanager" create avd --force --name "$avd_name" --path "$avd_dir" \
        --package "$image" 2>&1 | tee -a "$out/avd-create.log"
fi
test -s "$avd_dir/config.ini"
test -s "$ANDROID_AVD_HOME/$avd_name.ini"
# Exact 454x454 round panel; keep whatever else the profile set.
sed -i -E '/^(hw\.lcd\.width|hw\.lcd\.height|hw\.lcd\.density)=/d' "$avd_dir/config.ini"
printf 'hw.lcd.width=454\nhw.lcd.height=454\nhw.lcd.density=320\n' >>"$avd_dir/config.ini"
cp "$avd_dir/config.ini" "$out/avd-config.ini"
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
        timeout 10 adb logcat -d -t 800 >"$out/logcat.txt" 2>&1 || true
    fi
    kill "$emulator_pid" 2>/dev/null || true
}
trap cleanup EXIT
deadline=$((SECONDS + 420))
while :; do
    if ! kill -0 "$emulator_pid" 2>/dev/null; then
        echo "Wear emulator exited before Android finished booting" >&2
        exit 1
    fi
    if [[ "$(timeout 5 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then
        break
    fi
    if (( SECONDS >= deadline )); then
        echo "Wear OS boot timed out" >&2
        exit 124
    fi
    sleep 2
done
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard || true
adb shell svc power stayon true || true
adb shell settings put system screen_off_timeout 1800000 || true
adb shell settings put system font_scale 1.0
for setting in window_animation_scale transition_animation_scale animator_duration_scale; do
    adb shell settings put global "$setting" 0
done
adb shell wm size 454x454

# First-boot Wear SysUI: the emulator image starts unprovisioned/unpaired and SysUI keeps a
# "TrayInitializationOverlay" focused (run 48259173421: the instrumented test never got window focus).
# Mark setup as done (emulator-only, no user data) and let SysUI settle before any test.
mkdir -p "$out/diagnostics"
adb shell settings put global device_provisioned 1 || true
adb shell settings put secure user_setup_complete 1 || true
adb shell settings put secure tv_user_setup_complete 1 >/dev/null 2>&1 || true
adb shell settings put global setup_wizard_has_run 1 || true
adb shell am broadcast -a com.google.android.clockwork.action.TEST_MODE >/dev/null 2>&1 || true
adb shell pm disable-user --user 0 com.google.android.wearable.setupwizard >/dev/null 2>&1 || true
current_focus() { adb shell dumpsys window 2>/dev/null | tr -d '\r' | grep -m1 -E '^ *mCurrentFocus=' | sed 's/^ *//' || true; }
# Wait (and nudge) until focus leaves the overlay; a neutral system activity (Settings) is the probe.
# Never fatal: the test still has a pixel-verified path for an invisible overlay.
settle_focus() {
    local label=$1 log="$out/diagnostics/focus-settle-$1.txt" n=0 focus deadline=$((SECONDS + 150))
    adb shell am start -W -a android.settings.SETTINGS >/dev/null 2>&1 || true
    while :; do
        focus=$(current_focus)
        echo "t=$SECONDS n=$n $focus" >>"$log"
        if [[ -n "$focus" && "$focus" != *TrayInitializationOverlay* && "$focus" != *"mCurrentFocus=null"* ]]; then
            echo "settled: $focus" | tee -a "$log"; break
        fi
        if (( n % 5 == 0 && n <= 25 )); then
            adb exec-out screencap -p >"$out/diagnostics/settle-$label-$n.png" 2>/dev/null || true
        fi
        if (( SECONDS >= deadline )); then echo "not settled (overlay kept focus): $focus" | tee -a "$log"; break; fi
        case $((n % 5)) in
            1) adb shell input tap 227 227 || true ;;
            2) adb shell input swipe 227 400 227 60 250 || true ;;
            3) adb shell input keyevent KEYCODE_BACK || true ;;
            4) adb shell input keyevent KEYCODE_WAKEUP || true
               adb shell am start -W -a android.settings.SETTINGS >/dev/null 2>&1 || true ;;
        esac
        n=$((n + 1))
        sleep 3
    done
    adb shell dumpsys window windows 2>/dev/null | tr -d '\r' | grep -E 'Window #|mCurrentFocus|mFocusedApp|isVisible|mHasSurface' \
        >"$out/diagnostics/windows-$label.txt" || true
    adb shell input keyevent KEYCODE_BACK || true
}
settle_focus boot

apk=wear/build/outputs/apk/debug/wear-debug.apk
test_apk=wear/build/outputs/apk/androidTest/debug/wear-debug-androidTest.apk
test -s "$apk" && test -s "$test_apk"
adb install -t "$apk"
adb install -t "$test_apk"
package=com.TrainPilot.com
# Hungarian UI like the user's watch: per-app locale (API 33+); the image's system locale stays en-US.
adb shell cmd locale set-app-locales "$package" --locales hu-HU 2>&1 | tee "$out/app-locale.txt" || true
adb shell cmd locale get-app-locales "$package" 2>&1 | tee -a "$out/app-locale.txt" || true
states=(a-home-idle b-home-phone-controls c-home-watch-controls d-workout-watch e-workout-phone
    e2-workout-phone-awaiting f-overlay-watch g-overlay-phone h-handover-requesting i-workout-paused j-workout-no-signal k-quick-modes l-walk-timer)
# Same 454x454 px panel, three logical round sizes: density = 454 * 160 / dp.
declare -A densities=([176]=413 [192]=378 [216]=336)
for size in 176 192 216; do
    adb shell wm density "${densities[$size]}"
    sleep 3
    adb shell input keyevent KEYCODE_WAKEUP
    # A density change restarts SysUI windows; the overlay can come back.
    settle_focus "$size"
    # Only the preview's own output directory; no stale image from an earlier size can be pulled.
    adb shell run-as "$package" rm -rf files/wear-visual-preview
    adb logcat -c || true
    adb shell am instrument -w -r -e class com.repforge.app.wear.WearVisualPreviewTest -e sizeDp "$size" \
        "$package.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee "$out/instrumentation-$size.txt"
    # Diagnostics first, so a failed run still shows why (crash, finish, focus, watch face).
    mkdir -p "$out/diagnostics"
    timeout 20 adb logcat -d -v threadtime >"$out/diagnostics/logcat-$size-full.txt" 2>&1 || true
    grep -E ' F |FATAL|AndroidRuntime|TrainPilot|WearVisualPreview|ActivityTaskManager|ActivityManager: (Force|Kill|Process)' \
        "$out/diagnostics/logcat-$size-full.txt" >"$out/diagnostics/logcat-$size-filtered.txt" || true
    adb shell dumpsys activity activities 2>/dev/null | tr -d '\r' | grep -i -E 'wearvisual|mResumedActivity|topResumedActivity|mFocusedApp' \
        >"$out/diagnostics/activities-$size.txt" || true
    adb shell dumpsys window 2>/dev/null | tr -d '\r' | grep -E 'mCurrentFocus|mFocusedApp' >"$out/diagnostics/window-focus-$size.txt" || true
    adb exec-out screencap -p >"$out/diagnostics/after-$size.png" 2>/dev/null || true
    grep -Eq '^OK \(1 test\)' "$out/instrumentation-$size.txt"
    grep -q '^INSTRUMENTATION_CODE: -1' "$out/instrumentation-$size.txt"
    adb exec-out run-as "$package" cat "files/wear-visual-preview/meta-$size.json" >"$out/meta-$size.json"
    for kind in raw round; do
        mkdir -p "$out/$kind"
        for state in "${states[@]}"; do
            adb exec-out run-as "$package" cat "files/wear-visual-preview/$kind/$size-$state.png" >"$out/$kind/$size-$state.png"
        done
    done
done
adb shell wm density reset
export SOURCE_SHA="$(git rev-parse HEAD)"
export EMULATOR_API="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
export EMULATOR_FINGERPRINT="$(adb shell getprop ro.build.fingerprint | tr -d '\r')"
export WEAR_IMAGE="$image"
export STATE_COUNT="${#states[@]}"
python3 - <<'PY'
import hashlib, json, os, pathlib, struct
root = pathlib.Path("wear-visual-preview/emulator")
images = []
for path in sorted([*root.glob("raw/*.png"), *root.glob("round/*.png")]):
    raw = path.read_bytes()
    if len(raw) < 33 or raw[:8] != b"\x89PNG\r\n\x1a\n" or raw[12:16] != b"IHDR":
        raise SystemExit(f"Invalid PNG: {path}")
    width, height = struct.unpack(">II", raw[16:24])
    if not width or not height:
        raise SystemExit(f"Empty PNG: {path}")
    images.append(dict(file=str(path.relative_to(root)), width=width, height=height,
                       sha256=hashlib.sha256(raw).hexdigest()))
expected = int(os.environ["STATE_COUNT"]) * 3 * 2
if len(images) != expected:
    raise SystemExit(f"Expected {expected} screenshots, got {len(images)}")
sizes = {p.stem.split("-", 1)[1]: json.loads(p.read_text()) for p in sorted(root.glob("meta-*.json"))}
meta = dict(source="emulator (primary)", source_sha=os.environ["SOURCE_SHA"], api=os.environ["EMULATOR_API"],
            fingerprint=os.environ["EMULATOR_FINGERPRINT"], system_image=os.environ["WEAR_IMAGE"],
            screen_px="454x454", sizes=sizes,
            states="Debug-only DEMO fixtures in memory; no health payload (heart rate shows the missing state)",
            images=images)
(root / "manifest.json").write_text(json.dumps(meta, indent=2) + "\n")
PY
