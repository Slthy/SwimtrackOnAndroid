# SwimTrack Mobile

The app uses the current SwimTrack API at `https://gw-swimtrack.vercel.app/`. Sign in with an existing SwimTrack username and password. The live API currently supports bootstrap, schedule, logs, and dashboard; coach directory, profile editing, exercise editing, lifts, and reaction endpoints from the later patches are not deployed there yet.

Set `SWIMTRACK_API_BASE_URL=https://gw-swimtrack.vercel.app/` in ignored `local.properties` before building.

## Athlete and coach demo apps

Run `scripts/launch-demo-pair.sh` to build, install, and launch two separate apps on `Medium_Phone`. The script starts the emulator if needed. Both apps use the current REST API on `https://gw-swimtrack-dev-demo.vercel.app/`; they keep separate sign-in sessions. The coach app is left in the foreground, and Android Recents switches between them.

The script copies only the authorized `alessandro.borsato` and `coach.admin` entries from `~/random/swIA-dev-demo/credentials-swimtrack-dev-demo.json` into ignored `demo-login-credentials.txt` with mode `0600`. Open that file locally for the two usernames and passwords. Set `SWIMTRACK_DEMO_CREDENTIALS_SOURCE` if the source file lives elsewhere.

From the project root, run:

```bash
./gradlew app:installDebug
~/Android/Sdk/platform-tools/adb shell am start \
  -n com.aborsato.swimtrack/.MainActivity
```

If the emulator isn’t already running, start it first:

```bash
~/Android/Sdk/emulator/emulator -avd Medium_Phone
```
