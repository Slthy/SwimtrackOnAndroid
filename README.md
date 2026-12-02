# SwimTrack Mobile

Native Android API 33+ companion for the SwimTrack athlete and coach experiences. Athletes receive Home, Track Lift, Trends, History, Profile, and Reaction Training; coaches and admins receive Overview, Athletes, Entries, Schedule, and Exercises.

Copy the Firebase Android configuration to ignored `app/google-services.json` and set `SWIMTRACK_API_BASE_URL` in ignored `local.properties`. Authentication uses invited Firebase email accounts; Firebase stores identity while SwimTrack data remains in Supabase.

## Athlete and coach demo apps

Run `scripts/launch-demo-pair.sh` to build and launch the same debug APK on two `Medium_Phone` emulator instances. The first stays a portrait athlete phone; the second is configured as a landscape coach tablet. Separate devices keep their Firebase sessions independent.

Create ignored `demo-login-credentials.txt` with mode `0600` before launching. Set `SWIMTRACK_RESET_APP_DATA=1` only when a fresh pair of app sessions is required.

See `docs/configuration.md`, `docs/demo-script.md`, `docs/demo-coverage.md`, and `docs/physical-device-checklist.md` for configuration, verification, and demonstration guidance.

From the project root, run:

```bash
./gradlew :app:installDebug
~/Android/Sdk/platform-tools/adb shell am start \
  -n com.aborsato.swimtrack/.MainActivity
```

If the emulator isn’t already running, start it first:

```bash
~/Android/Sdk/emulator/emulator -avd Medium_Phone
```
