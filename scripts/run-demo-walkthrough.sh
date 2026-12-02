#!/usr/bin/env bash
set -euo pipefail

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk_dir="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
adb_bin="$sdk_dir/platform-tools/adb"
athlete="${SWIMTRACK_ATHLETE_DEVICE:-emulator-5554}"
coach="${SWIMTRACK_COACH_DEVICE:-emulator-5556}"
package_name="com.aborsato.swimtrack"
credentials="$root_dir/demo-login-credentials.txt"
password="$(awk '/^Password:/{print $2; exit}' "$credentials")"

xml_escape() { printf '%s' "$1" | sed 's/&/\&amp;/g; s/"/\&quot;/g'; }

dump_xml() {
  local serial="$1"
  "$adb_bin" -s "$serial" shell uiautomator dump /sdcard/swimtrack-window.xml >/dev/null 2>&1
  "$adb_bin" -s "$serial" exec-out cat /sdcard/swimtrack-window.xml
}

tap_text() {
  local serial="$1" raw="$2" attempts="${3:-6}" target xml node
  target="$(xml_escape "$raw")"
  for _ in $(seq 1 "$attempts"); do
    xml="$(dump_xml "$serial")"
    node="$(printf '%s' "$xml" | rg -o "<node[^>]*text=\"$target\"[^>]*>" | head -1 || true)"
    if [[ "$node" =~ bounds=\"\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]\" ]]; then
      "$adb_bin" -s "$serial" shell input tap "$(( (BASH_REMATCH[1]+BASH_REMATCH[3])/2 ))" "$(( (BASH_REMATCH[2]+BASH_REMATCH[4])/2 ))"
      return 0
    fi
    sleep 1
  done
  echo "Could not find '$raw' on $serial" >&2
  return 1
}

enter_text() {
  local serial="$1" label="$2" value="$3" clear="${4:-0}"
  tap_text "$serial" "$label"
  if [[ "$clear" == "1" ]]; then
    "$adb_bin" -s "$serial" shell input keyevent 123
    for _ in {1..24}; do "$adb_bin" -s "$serial" shell input keyevent 67; done
  fi
  "$adb_bin" -s "$serial" shell input text "$value"
}

refresh_app() {
  local serial="$1"
  "$adb_bin" -s "$serial" shell am force-stop "$package_name"
  "$adb_bin" -s "$serial" shell am start -W -n "$package_name/.MainActivity" >/dev/null
  sleep 5
}

run_reaction_round() {
  "$adb_bin" -s "$athlete" emu sensor set acceleration 0:0:9.81 >/dev/null
  tap_text "$athlete" "Start round"
  for trial in {1..20}; do
    local matched=0 xml
    for _ in {1..20}; do
      xml="$(dump_xml "$athlete")"
      if [[ "$xml" == *'content-desc="Tilt left"'* ]]; then
        "$adb_bin" -s "$athlete" emu sensor set acceleration -3.5:0:9.2 >/dev/null
        matched=1
        break
      fi
      if [[ "$xml" == *'content-desc="Tilt right"'* ]]; then
        "$adb_bin" -s "$athlete" emu sensor set acceleration 3.5:0:9.2 >/dev/null
        matched=1
        break
      fi
      sleep 0.25
    done
    if [[ "$matched" != "1" ]]; then
      echo "Reaction cue $trial was not detected." >&2
      return 1
    fi
    sleep 0.35
    "$adb_bin" -s "$athlete" emu sensor set acceleration 0:0:9.81 >/dev/null
    sleep 0.7
  done
  sleep 6
}

# Authentication and role routing.
sleep 4
tap_text "$athlete" "Create an account"
sleep 3
enter_text "$athlete" "Email" "athlete.demo1@example.com"
enter_text "$athlete" "Password" "Mismatch1!"
enter_text "$athlete" "Confirm password" "Mismatch2!"
"$adb_bin" -s "$athlete" shell input keyevent 4
tap_text "$athlete" "Sign up"
sleep 4
tap_text "$athlete" "Back to login"
sleep 2
enter_text "$athlete" "Email" "athlete.demo1@example.com"
enter_text "$athlete" "Password" "$password"
"$adb_bin" -s "$athlete" shell input keyevent 4
tap_text "$athlete" "Sign in"

enter_text "$coach" "Email" "coach.demo1@example.com"
enter_text "$coach" "Password" "$password"
"$adb_bin" -s "$coach" shell input keyevent 4
tap_text "$coach" "Sign in"
sleep 10

# Daily wellness on Monday November 30.
"$adb_bin" -s "$athlete" shell input tap 135 820
sleep 3
tap_text "$athlete" "Daily wellness"
sleep 3
enter_text "$athlete" "Sleep hours" "7.5"
enter_text "$athlete" "Resting heart rate" "52"
"$adb_bin" -s "$athlete" shell input keyevent 4
tap_text "$athlete" "Save"
sleep 8
refresh_app "$coach"
tap_text "$coach" "Entries"
sleep 7

# Swim test submission with stroke-specific fields.
"$adb_bin" -s "$athlete" shell input tap 350 1350
sleep 3
enter_text "$athlete" "25-yard time" "12.40"
enter_text "$athlete" "Stroke count" "18"
enter_text "$athlete" "Kick count" "12"
"$adb_bin" -s "$athlete" shell input keyevent 4
tap_text "$athlete" "Save"
sleep 8
refresh_app "$coach"
tap_text "$coach" "Entries"
sleep 6
tap_text "$coach" "Test"
sleep 5

# Athlete lift, progress, and history surfaces.
tap_text "$athlete" "Track lift"
sleep 7
"$adb_bin" -s "$athlete" shell input swipe 540 1850 540 650 700
sleep 5
tap_text "$athlete" "Trends"
sleep 7
"$adb_bin" -s "$athlete" shell input swipe 540 1900 540 500 700
"$adb_bin" -s "$athlete" shell input swipe 540 1900 540 500 700
sleep 5

# Full 20-trial reaction round and persistence.
tap_text "$athlete" "Start reaction round"
sleep 3
run_reaction_round
sleep 4
tap_text "$athlete" "Back"
sleep 5

# History/profile and coach management surfaces.
tap_text "$athlete" "History"
sleep 6
tap_text "$athlete" "Test"
sleep 4
tap_text "$athlete" "Profile"
sleep 7

tap_text "$coach" "Athletes"
sleep 7
enter_text "$coach" "Search athletes" "Alessandro"
"$adb_bin" -s "$coach" shell input keyevent 4
sleep 5
tap_text "$coach" "Alessandro Borsato"
sleep 5
tap_text "$coach" "Schedule"
sleep 7
tap_text "$coach" "Exercises"
sleep 7

# Italian resources on the athlete side.
"$adb_bin" -s "$athlete" shell cmd locale set-app-locales "$package_name" --user 0 --locales it
refresh_app "$athlete"
sleep 6
tap_text "$athlete" "Progressi"
sleep 6
"$adb_bin" -s "$athlete" shell input swipe 540 1900 540 500 700
sleep 4

# End on the two role-specific home surfaces.
tap_text "$athlete" "Oggi"
tap_text "$coach" "Overview"
sleep 8
