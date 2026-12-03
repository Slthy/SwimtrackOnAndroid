#!/usr/bin/env bash
set -euo pipefail

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk_dir="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
adb_bin="$sdk_dir/platform-tools/adb"
emulator_bin="$sdk_dir/emulator/emulator"
avd_name="${SWIMTRACK_DEMO_AVD:-Medium_Phone}"
athlete_device="emulator-5554"
coach_device="emulator-5556"
package_name="com.aborsato.swimtrack"
credentials_file="$root_dir/demo-login-credentials.txt"

if [[ ! -x "$adb_bin" || ! -x "$emulator_bin" ]]; then
  echo "Android SDK tools were not found under $sdk_dir." >&2
  exit 1
fi
if [[ ! -f "$credentials_file" ]]; then
  echo "Create the ignored demo-login-credentials.txt before launching the pair." >&2
  exit 1
fi

start_emulator() {
  local serial="$1"
  local port="${serial#emulator-}"
  if "$adb_bin" devices | awk '{print $1}' | grep -qx "$serial"; then
    return
  fi
  setsid "$emulator_bin" -avd "$avd_name" -read-only -no-snapshot-save -port "$port" \
    < /dev/null > "/tmp/swimtrack-${serial}.log" 2>&1 &
}

wait_for_boot() {
  local serial="$1"
  "$adb_bin" -s "$serial" wait-for-device
  for _ in {1..90}; do
    if [[ "$("$adb_bin" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; then
      return
    fi
    sleep 2
  done
  echo "$serial did not finish booting." >&2
  exit 1
}

start_emulator "$athlete_device"
start_emulator "$coach_device"
wait_for_boot "$athlete_device"
wait_for_boot "$coach_device"


# Athlete stays phone-sized and portrait. Coach uses a readable tablet-sized
# landscape display; the previous 160 dpi setting made the coach UI too small.
"$adb_bin" -s "$athlete_device" shell wm size reset
"$adb_bin" -s "$athlete_device" shell wm density reset
"$adb_bin" -s "$athlete_device" shell settings put system accelerometer_rotation 0
"$adb_bin" -s "$athlete_device" shell settings put system user_rotation 0
"$adb_bin" -s "$coach_device" shell wm size 1280x800
"$adb_bin" -s "$coach_device" shell wm density 240
"$adb_bin" -s "$coach_device" shell settings put system accelerometer_rotation 0
"$adb_bin" -s "$coach_device" shell settings put system user_rotation 0

cd "$root_dir"
./gradlew --quiet :app:assembleDebug
for serial in "$athlete_device" "$coach_device"; do
  "$adb_bin" -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null
  if [[ "${SWIMTRACK_RESET_APP_DATA:-0}" == "1" ]]; then
    "$adb_bin" -s "$serial" shell pm clear "$package_name" >/dev/null
  fi
  "$adb_bin" -s "$serial" shell am start -W -n "$package_name/.MainActivity" >/dev/null
done

echo "Athlete: $athlete_device (portrait phone)"
echo "Coach:   $coach_device (landscape tablet)"
echo "Credentials: $credentials_file (mode $(stat -c '%a' "$credentials_file"))"
