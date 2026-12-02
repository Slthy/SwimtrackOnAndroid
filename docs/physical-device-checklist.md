# Physical-device verification checklist

- Install on an Android 13/API 33 or newer phone with Google Play services.
- Verify portrait layout, edge-to-edge insets, keyboard resizing, dark mode, and 48dp-or-larger controls.
- Sign in with an invited athlete and confirm that Home, Track Lift, Trends, History, and Profile match the same athlete on the website.
- Submit a disposable wellness entry, verify it on the website, then replace it through the duplicate confirmation dialog.
- Complete a swim/test entry and confirm stroke-specific values and completion state.
- Deny network access or enable airplane mode; confirm retry messages and no crash.
- Start a reaction round while seated. Verify neutral calibration, ten left/ten right cues, wrong-direction errors, and readable score.
- Background the app during calibration, waiting, and cue phases; confirm that the partial round is discarded and never saved.
- Rotate or move the phone aggressively during calibration; confirm a recoverable error.
- Change system language between English and Italian and inspect every screen.
- Enable TalkBack and verify task status, cue direction, form labels, validation, and buttons are announced.
- Sign out and confirm Login returns with remembered values only when the switch was enabled.
- Install the same APK on an API-33+ tablet and sign in as a coach/admin.
- Verify the persistent sidebar and expanded content at portrait and landscape tablet widths.
- Compare Overview analytics, Athletes, Entries, Schedule, and Exercises with the same staff account on the website.
- Create and cancel a disposable practice, restore it, and verify the website reflects each change.
- Create a disposable exercise, archive/restore it, and verify the website dictionary reflects each change.
- Confirm athlete accounts receive HTTP 403 for staff-only native endpoints and the UI never displays coach destinations.
