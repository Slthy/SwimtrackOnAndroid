# SwimTrack Mobile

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
