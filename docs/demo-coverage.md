# Project proposal coverage

| Proposal requirement | Demonstration | Automated/runtime evidence |
| --- | --- | --- |
| Login, Sign Up, password confirmation | Opening authentication segment | Authentication instrumentation smoke test and Firebase preview sign-in |
| Remember credentials and session restore | Login toggle, relaunch, sign-out | Encrypted DataStore and Firebase auth-state observation |
| Today / Schedule | Seven-day rail and task cards | Live schedule endpoint and role-routing tests |
| Daily Wellness | Complete and submit all five fields | Validation tests plus coach-side readback |
| Swim Session and Test Log | Practice/test RPE, fatigue, time, stroke and counts | Validation tests plus live readback |
| Reaction Training Game | Full calibrated 20-trial round | Balanced-direction and scoring unit tests; saved reaction endpoint |
| Progress | Summary, wellness, effort, swim change, reaction history | Live analytics and reaction-history calls |
| Loading, empty, validation and retry states | Progress indicators, empty cards, invalid form and offline retry | Unit, instrumentation and runtime checks |
| API 33+, Kotlin and Compose | Same APK on phone and tablet emulators | Gradle configuration and debug build |
| English and Italian | Locale switch during the recording | Resource compilation and visual pass |
| Coach counterpart | Overview, Athletes, Entries, Schedule and Exercises | Staff authorization and live endpoint checks |
