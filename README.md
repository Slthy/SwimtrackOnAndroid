# SwimTrack Mobile

Android API 33+ companion for the existing GW SwimTrack athlete API.

1. Run `./gradlew testDebugUnitTest assembleDebug`.
2. From the project root, run:

```bash
./gradlew app:installDebug
~/Android/Sdk/platform-tools/adb shell am start \
  -n com.aborsato.swimtrack/.MainActivity
```

3. If the emulator isn’t already running, start it first:

```bash
~/Android/Sdk/emulator/emulator -avd Medium_Phone
```
