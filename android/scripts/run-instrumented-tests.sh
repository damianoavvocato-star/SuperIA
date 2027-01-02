#!/usr/bin/env bash
# Runs instrumentation directly through adb to avoid UTP's failing streaming installer.
set -uo pipefail

DIAG_DIR="$PWD/app/build/diagnostics"
mkdir -p "$DIAG_DIR"
TEST_RUNNER="it.superiaprivata.app.test/androidx.test.runner.AndroidJUnitRunner"
APP_APK="app/build/outputs/apk/debug/app-debug.apk"
TEST_APK="app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
LOGCAT_PID=""

capture_diagnostics() {
  if [[ -n "$LOGCAT_PID" ]]; then
    kill "$LOGCAT_PID" 2>/dev/null || true
    wait "$LOGCAT_PID" 2>/dev/null || true
  fi
  timeout 12s adb shell dumpsys activity processes > "$DIAG_DIR/activity-processes.txt" 2>&1 || true
  timeout 12s adb shell dumpsys activity lastanr > "$DIAG_DIR/last-anr.txt" 2>&1 || true
  timeout 12s adb shell dumpsys meminfo > "$DIAG_DIR/emulator-meminfo.txt" 2>&1 || true
  timeout 12s adb shell dumpsys meminfo it.superiaprivata.app > "$DIAG_DIR/superia-meminfo.txt" 2>&1 || true
  adb shell ps -A -T > "$DIAG_DIR/process-threads.txt" 2>&1 || true
}
trap capture_diagnostics EXIT

adb wait-for-device
adb logcat -c || true
adb logcat -v threadtime > "$DIAG_DIR/emulator-logcat.txt" 2>&1 &
LOGCAT_PID=$!

ready=0
for attempt in $(seq 1 90); do
  boot="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
  package_service="$(adb shell service check package 2>&1 || true)"
  # sys.boot_completed can become 1 before PackageManager is actually registered.
  # "pm list packages" may exit zero while printing "Can't find service: package",
  # so require real package output rather than relying on its exit status.
  package_list="$(timeout 20s adb shell pm list packages 2>&1 || true)"
  if [[ "$boot" == "1" ]] && grep -q "found" <<< "$package_service" && grep -q '^package:' <<< "$package_list"; then
    ready=1
    break
  fi
  sleep 2
done
if [[ "$ready" -ne 1 ]]; then
  echo "Emulator/package manager did not become ready" | tee "$DIAG_DIR/emulator-readiness-failure.txt"
  adb shell getprop > "$DIAG_DIR/emulator-getprop.txt" 2>&1 || true
  exit 70
fi

build_status=1
for attempt in 1 2 3; do
  build_log="$(mktemp)"
  if gradle --no-daemon assembleDebug assembleDebugAndroidTest >"$build_log" 2>&1; then
    cat "$build_log"
    rm -f "$build_log"
    build_status=0
    break
  else
    build_status=$?
  fi
  cat "$build_log"
  if ! grep -Eq 'HTTP 429|status code 429|Too Many Requests' "$build_log"; then
    rm -f "$build_log"
    echo "Gradle test APK build failed: $build_status"
    exit "$build_status"
  fi
  rm -f "$build_log"
  if [[ "$attempt" -lt 3 ]]; then
    echo "Maven Central rate-limited the emulator build; retry $attempt/3 after $((attempt * 30)) seconds."
    sleep "$((attempt * 30))"
  fi
done
if [[ "$build_status" -ne 0 ]]; then
  echo "Maven Central continued returning HTTP 429 after three attempts."
  exit "$build_status"
fi

# --no-streaming uses adb push + package-manager install instead of the
# ddmlib install-write streaming path that failed before any test could start.
adb install --no-streaming -r "$APP_APK" 2>&1 | tee "$DIAG_DIR/install-app.txt"
install_status=${PIPESTATUS[0]}
if [[ "$install_status" -ne 0 ]]; then
  echo "Application APK installation failed: $install_status"
  exit "$install_status"
fi
adb install --no-streaming -r -t "$TEST_APK" 2>&1 | tee "$DIAG_DIR/install-test-apk.txt"
install_status=${PIPESTATUS[0]}
if [[ "$install_status" -ne 0 ]]; then
  echo "Instrumentation APK installation failed: $install_status"
  exit "$install_status"
fi

run_instrumentation() {
  local label="$1"
  shift
  local output="$DIAG_DIR/instrumentation-$label.txt"
  set +e
  timeout 1200s adb shell am instrument -w "$@" "$TEST_RUNNER" 2>&1 | tee "$output"
  local result=${PIPESTATUS[0]}
  set -e
  if [[ "$result" -ne 0 ]] || grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED' "$output" || ! grep -Eq 'OK \([0-9]+ tests?\)' "$output"; then
    echo "Instrumentation phase '$label' failed; see $output"
    return 1
  fi
  return 0
}

# Capture the device codec inventory before export tests. This diagnostic class
# was previously compiled but never selected by the instrumentation script.
run_instrumentation codec-diagnostics -e class it.superiaprivata.app.editor.EditorVideoCodecDiagnosticsInstrumentedTest || exit 1

# Run the media export proof first so an unrelated chat-process recovery
# failure cannot prevent the crossfade result from being collected.
run_instrumentation crossfade-prototype -e class it.superiaprivata.app.editor.EditorCrossfadePrototypeInstrumentedTest || exit 1
run_instrumentation process-restart-write -e class it.superiaprivata.app.chat.ProcessRestartRecoveryInstrumentedTest#writePendingStateForProcessRestart || exit 1
adb shell am force-stop it.superiaprivata.app
run_instrumentation process-restart-verify -e phase process-restart-verify -e class it.superiaprivata.app.chat.ProcessRestartRecoveryInstrumentedTest#verifyPendingStateAfterProcessRestart || exit 1
run_instrumentation full-suite -e notClass it.superiaprivata.app.editor.EditorCrossfadePrototypeInstrumentedTest || exit 1
echo "All instrumentation phases passed."
