# Captioned 7–9 minute athlete and coach demo

The athlete phone remains on the left and the coach tablet on the right. Dynamic team and athlete names remain exactly as supplied by the dev-demo API. Use only the synthetic dev-demo accounts and disposable records identified below.

| Time | Athlete phone | Coach tablet | Caption |
| --- | --- | --- | --- |
| 0:00–0:20 | Login screen | Login screen | One adaptive APK, two role-based experiences |
| 0:20–0:55 | Open Sign Up, trigger mismatched-password validation, return to Login, show remembered credentials | Sign in with the invited coach email | Invited Firebase accounts; encrypted local credential storage |
| 0:55–1:30 | Sign in and show Home, seven-day rail, and pending/completed task text | Show persistent sidebar and Overview analytics | Live schedule, logs, and analytics from SwimTrack |
| 1:30–2:10 | Select a date with no wellness entry and submit soreness 4, stress 5, nutrition 8, sleep 7.5, resting HR 52 | Refresh Entries and show the new wellness row | Athlete submission appears immediately for staff |
| 2:10–2:55 | Open a pending swim test; enter RPE 7, fatigue 6, freestyle, 25y 12.40, 18 strokes, 12 kicks | Filter Entries to tests and show the saved result | Test-specific metrics and completion state |
| 2:55–3:35 | Open Track Lift, show blocks/sets, enter one representative load/repetition result, RPE 6, fatigue 5, and save | Open Schedule and show the lift plus submission count | Assigned lift plan and set-level tracking |
| 3:35–4:15 | Open Trends and show summary, wellness, effort, like-for-like swim changes, and empty/current reaction history | Show readiness attention and team effort | Individual and team performance views |
| 4:15–5:25 | Start Reaction Training, calibrate, and complete all 20 balanced trials with emulator sensor input | Keep Overview visible | Ten left and ten right cues; median time, accuracy, and errors |
| 5:25–5:50 | Return to Trends and show the saved reaction result | Refresh Entries/Overview | Completed rounds persist; interrupted rounds do not |
| 5:50–6:20 | Show History filters and Profile/lift-time editing without changing identity fields | Search the athlete and open assignment detail | Athlete history and profile context |
| 6:20–7:10 | Keep Schedule visible for cross-role confirmation | Create `DEMO · Mobile walkthrough`, cancel it, and restore it | Coach schedule mutations are reflected live |
| 7:10–7:40 | Keep Profile or History visible | Create `DEMO · Band pull`, archive it, enable archived results, and restore it | Exercise dictionary lifecycle |
| 7:40–8:05 | Disable network, refresh, show recoverable error, restore network, retry | Remain online | Loading, error, and retry behavior without a crash |
| 8:05–8:30 | Switch app locale to Italian and show Home and Reaction Training | Show English coach UI | Built-in interface text is localized; API content is unchanged |
| 8:30–8:50 | Sign out | Sign out | Separate sessions, same APK, existing website unchanged |

## Recording notes

- Never expose passwords, Firebase tokens, service keys, or production URLs.
- Keep `DEV DEMO · SYNTHETIC DATA` visible whenever the web app is used for verification.
- Record the full 20-trial reaction round; do not edit out incorrect responses.
- If the selected form was submitted before capture, preserve its exact row first, delete only that athlete/date/occurrence row in dev-demo, and verify the reset before recording.
- Record IDs for every disposable practice, exercise, log, lift submission, reaction session, invitation, and Firebase user so cleanup can restore the pre-demo state.
