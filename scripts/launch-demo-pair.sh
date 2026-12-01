#!/usr/bin/env bash
set -euo pipefail
umask 077

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk_dir="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
adb_bin="$sdk_dir/platform-tools/adb"
emulator_bin="$sdk_dir/emulator/emulator"
credentials_source="${SWIMTRACK_DEMO_CREDENTIALS_SOURCE:-$HOME/random/swIA-dev-demo/credentials-swimtrack-dev-demo.json}"
credentials_output="$root_dir/demo-login-credentials.txt"

if [[ ! -x "$adb_bin" || ! -x "$emulator_bin" ]]; then
  echo "Android SDK tools were not found under $sdk_dir." >&2
  exit 1
fi
if [[ ! -f "$credentials_source" ]]; then
  echo "Demo credentials file not found: $credentials_source" >&2
  exit 1
fi

python3 - "$credentials_source" "$credentials_output" <<'PY'
import json
import os
import sys

source, output = sys.argv[1:]
with open(source, encoding="utf-8") as file:
    accounts = json.load(file)

def account(username, allowed_roles):
    matches = [item for item in accounts if item.get("username") == username]
    if len(matches) != 1 or matches[0].get("role") not in allowed_roles or not matches[0].get("password"):
        raise SystemExit(f"Missing or invalid demo credential for {username}.")
    return matches[0]

athlete = account("alessandro.borsato", {"athlete"})
coach = account("coach.admin", {"coach", "admin"})
content = (
    "SwimTrack dev demo | https://gw-swimtrack-dev-demo.vercel.app/\n\n"
    "ATHLETE | SwimTrack Athlete Demo\n"
    f"Username: {athlete['username']}\nPassword: {athlete['password']}\n\n"
    "COACH / ADMIN | SwimTrack Coach Demo\n"
    f"Username: {coach['username']}\nPassword: {coach['password']}\n\n"
    "The apps keep separate sign-in sessions. Switch between them with Android Recents.\n"
)
with open(output, "w", encoding="utf-8") as file:
    file.write(content)
os.chmod(output, 0o600)
PY
echo "Wrote restricted demo login file: $credentials_output"

mapfile -t devices < <("$adb_bin" devices | awk '$1 ~ /^emulator-/ && $2 == "device" { print $1 }')
if [[ ${#devices[@]} -eq 0 ]]; then
  echo "Starting Android emulator Medium_Phone..."
  setsid "$emulator_bin" -avd Medium_Phone -no-snapshot-save \
    < /dev/null > /tmp/swimtrack-demo-emulator.log 2>&1 &
  for _ in {1..60}; do
    mapfile -t devices < <("$adb_bin" devices | awk '$1 ~ /^emulator-/ && $2 == "device" { print $1 }')
    [[ ${#devices[@]} -gt 0 ]] && break
    sleep 2
  done
fi
if [[ ${#devices[@]} -ne 1 ]]; then
  echo "Expected exactly one running Android emulator; found ${#devices[@]}." >&2
  exit 1
fi
device="${devices[0]}"
for _ in {1..60}; do
  [[ "$("$adb_bin" -s "$device" shell getprop sys.boot_completed | tr -d '\r')" == "1" ]] && break
  sleep 2
done
if [[ "$("$adb_bin" -s "$device" shell getprop sys.boot_completed | tr -d '\r')" != "1" ]]; then
  echo "The Android emulator did not finish booting." >&2
  exit 1
fi

cd "$root_dir"
./gradlew --quiet :app:assembleAthleteDemo :app:assembleCoachDemo
"$adb_bin" -s "$device" install -r app/build/outputs/apk/athleteDemo/app-athleteDemo.apk
"$adb_bin" -s "$device" install -r app/build/outputs/apk/coachDemo/app-coachDemo.apk
"$adb_bin" -s "$device" shell am start -n com.aborsato.swimtrack.athlete/com.aborsato.swimtrack.MainActivity
"$adb_bin" -s "$device" shell am start -n com.aborsato.swimtrack.coach/com.aborsato.swimtrack.MainActivity
echo "Both apps are installed and launched. Coach is in the foreground; use Recents to switch to Athlete."
