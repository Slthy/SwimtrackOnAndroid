# SwimTrack Mobile executive summary

SwimTrack Mobile is an Android API 33+ native counterpart to the current athlete and coach website. It preserves the website and consumes its authenticated native API for daily workflows, lift tracking, individual and team analytics, athlete management, schedule operations, and the exercise dictionary. One adaptive APK supports phone bottom navigation and a tablet sidebar.

The app adds one deliberately narrow capability: a seated, 20-trial left/right reaction exercise. The device calibrates a neutral position, presents ten cues in each direction after randomized delays, detects a fixed horizontal tilt threshold, and reports median correct response time, accuracy, and errors. Scores are training history only; they are not medical advice or a claim about swimming-start performance.

Authentication uses one Firebase email/password flow for athletes, coaches, and admins, created only from one-time invitations for existing active Supabase profiles. Firebase UIDs match existing profile UUIDs; the native API verifies the Firebase token and enforces profile and role scope before using its server-side Supabase client. Firebase stores identity only, while SwimTrack records remain in Supabase. Credentials remembered by the user are encrypted with Android Keystore before DataStore persistence.

All demo schedule, log, lift, athlete, exercise, and analytics views use live synthetic dev-demo data through an isolated preview API. Mock data is confined to tests and Compose development previews. The application includes English and Italian resources, loading/empty/error states, retry paths, accessible labels, non-color status text, and interruption-safe reaction rounds. Admin-only account lifecycle operations remain intentionally web-only.
