# Configuration

## Android

- Package: `com.aborsato.swimtrack`
- Minimum API: 33
- Copy the untracked Firebase file to `app/google-services.json`.
- Add the isolated mobile-demo preview URL as `SWIMTRACK_API_BASE_URL` in untracked `local.properties`.

The Google Services plugin is applied only when the JSON file exists, so the source-only weekly patches still compile and show a useful configuration error.

## SwimTrack API

The dev-demo database already contains migrations `0023_mobile_firebase_invites.sql`, `0024_reaction_sessions.sql`, and `0025_mobile_firebase_profile_invites.sql`. Deploy the temporary native routes to an unpromoted Vercel preview and configure these variables for Preview only:

- `NATIVE_FIREBASE_AUTH_ENABLED=true`
- `FIREBASE_PROJECT_ID=swimtrack-mobile-aborsato`
- `FIREBASE_CLIENT_EMAIL`
- `FIREBASE_PRIVATE_KEY`
- `MOBILE_SIGNUP_EMAIL_HASH_SECRET` (at least 32 random characters)

Local development may instead set `GOOGLE_APPLICATION_CREDENTIALS` to an external service-account JSON. Never place that file in this repository.

Invite an existing active athlete, coach, or admin only after the migrations are applied. The Firebase UID remains the existing Supabase profile UUID:

```bash
npm run mobile:invite -- --username=athlete.username --email=athlete@example.com
```

For the disposable demo, provision only the two reserved example addresses:

```bash
npm run mobile:invite -- --username=alessandro.borsato --email=athlete.demo@example.com
npm run mobile:invite -- --username=coach.admin --email=coach.demo@example.com
```

Firebase is identity-only. All application records remain in Supabase; do not enable or populate Firestore for this app.

The public dev-demo deployment is not promoted or modified. After the MP4 is accepted, remove the preview deployment and Preview-only Firebase variables, then delete only the captured demo users, invitations, and disposable rows.
