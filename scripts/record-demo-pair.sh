#!/usr/bin/env bash
set -euo pipefail

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk_dir="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
adb_bin="$sdk_dir/platform-tools/adb"
athlete_device="${SWIMTRACK_ATHLETE_DEVICE:-emulator-5554}"
coach_device="${SWIMTRACK_COACH_DEVICE:-emulator-5556}"
output_dir="$root_dir/demo-output/$(date +%Y%m%d-%H%M%S)"
athlete_remote="/sdcard/swimtrack-athlete.mp4"
coach_remote="/sdcard/swimtrack-coach.mp4"

mkdir -p "$output_dir"
for serial in "$athlete_device" "$coach_device"; do
  "$adb_bin" -s "$serial" get-state >/dev/null
  if "$adb_bin" -s "$serial" shell pidof screenrecord >/dev/null 2>&1; then
    echo "A recording is already running on $serial; refusing to interfere." >&2
    exit 1
  fi
  "$adb_bin" -s "$serial" shell rm -f /sdcard/swimtrack-athlete.mp4 /sdcard/swimtrack-coach.mp4
  "$adb_bin" -s "$serial" shell settings put system show_touches 1
done

"$adb_bin" -s "$athlete_device" shell screenrecord --time-limit 0 --bit-rate 8M "$athlete_remote" &
athlete_pid=$!
"$adb_bin" -s "$coach_device" shell screenrecord --time-limit 0 --bit-rate 8M "$coach_remote" &
coach_pid=$!

cleanup_recorders() {
  for serial in "$athlete_device" "$coach_device"; do
    remote_pid="$("$adb_bin" -s "$serial" shell pidof screenrecord 2>/dev/null | tr -d '\r' || true)"
    if [[ "$remote_pid" =~ ^[0-9]+$ ]]; then
      "$adb_bin" -s "$serial" shell kill -2 "$remote_pid" || true
    fi
  done
  wait "$athlete_pid" 2>/dev/null || true
  wait "$coach_pid" 2>/dev/null || true
}
trap cleanup_recorders EXIT INT TERM

echo "Recording both devices to $output_dir."
walkthrough_status=0
if [[ "${1:-}" == "--automated" ]]; then
  "$root_dir/scripts/run-demo-walkthrough.sh" || walkthrough_status=$?
else
  echo "Press Enter after the walkthrough is complete."
  read -r
fi
cleanup_recorders
trap - EXIT INT TERM

"$adb_bin" -s "$athlete_device" pull "$athlete_remote" "$output_dir/athlete-raw.mp4" >/dev/null
"$adb_bin" -s "$coach_device" pull "$coach_remote" "$output_dir/coach-raw.mp4" >/dev/null

filter="[0:v]scale=-2:980,pad=600:1080:(ow-iw)/2:70:black[a];[1:v]scale=1280:-2,pad=1320:1080:(ow-iw)/2:(oh-ih)/2:black[c];[a][c]hstack=inputs=2,drawtext=fontfile=/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf:text=ATHLETE:x=30:y=20:fontsize=28:fontcolor=white:box=1:boxcolor=0x082A40CC,drawtext=fontfile=/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf:text=COACH:x=650:y=20:fontsize=28:fontcolor=white:box=1:boxcolor=0x082A40CC[v]"

ffmpeg -y -i "$output_dir/athlete-raw.mp4" -i "$output_dir/coach-raw.mp4" \
  -filter_complex "$filter" -map '[v]' -r 30 -c:v libx264 -preset medium -crf 20 \
  -pix_fmt yuv420p -movflags +faststart -shortest "$output_dir/swimtrack-mobile-demo-side-by-side.mp4"

ffprobe -v error -show_entries format=duration:stream=codec_name,width,height,r_frame_rate \
  -of default=noprint_wrappers=1 "$output_dir/swimtrack-mobile-demo-side-by-side.mp4"
exit "$walkthrough_status"
