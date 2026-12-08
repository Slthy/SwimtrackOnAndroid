<div class="cover" markdown="1">
<div class="cover-kicker">PROJECT 2 · FINAL REPORT</div>

# SwimTrack Mobile

**Executive summary and detailed project report**

Alessandro Borsato  
December 8, 2026
</div>

## Executive summary

SwimTrack Mobile is a native Android companion to my existing SwimTrack web application. It gives athletes a focused way to see scheduled training, submit wellness and practice records, review progress, and complete a motion-controlled reaction exercise. Coaches can review athlete entries and use team views. The app is written in Kotlin with Jetpack Compose and supports Android API 33 and later.

The project meets the two planned complexities in different ways. First, it calls the existing SwimTrack REST API for schedules, logs, analytics, and reaction-session history. Second, it uses the phone accelerometer to measure responses to left and right cues in a 20-trial reaction exercise. Firebase Authentication provides email/password sign-in and registration. Registration is limited to email addresses already invited to the SwimTrack team. The app has English and Italian resources, with both languages shown in the accompanying demonstration.

## Project and screen design

The Android client shares the underlying SwimTrack service with the web client, keeping daily records and schedules in one place. Athlete navigation centers on **Today**, **Progress**, and **Reaction Training**; task cards open the wellness, swim-practice, or swim-test form that matches the selected schedule item. The app also offers history, lift tracking, and profile views. Coach navigation includes an overview, athlete directory, entries, schedule, and exercise dictionary. Phone navigation uses a bottom bar; wider layouts use a sidebar.

<div class="figure-grid">
  <figure><img src="screenshots/project-report/home-english.png" alt="SwimTrack Today screen in English"><figcaption>Figure 1. Athlete Today in English, with scheduled tasks and recent performance.</figcaption></figure>
  <figure><img src="screenshots/project-report/home-italian.png" alt="SwimTrack Oggi screen in Italian"><figcaption>Figure 2. The same athlete screen after switching the app language to Italian.</figcaption></figure>
</div>

The Today screen combines a seven-day date selector, task completion states, and recent performance. Selecting a day reloads its schedule. The wellness form collects sleep, soreness, academic stress, nutrition, and optional resting heart rate. Practice and test forms collect session effort and fatigue; a test can also include event-specific swim measurements. After a successful submission, the app reloads server data. In the recorded walkthrough, a coach opens Entries and sees the athlete's saved wellness and practice records.

## Required complexity 1: SwimTrack REST API

The app uses Retrofit and OkHttp to call `/api/native/v1/` endpoints. A Firebase ID token accompanies authenticated requests, while the server checks the user's profile and role before returning or changing SwimTrack data. The Android client does not connect directly to the application database. Main calls include **GET schedule** for Today, **GET/POST logs** for submissions and history, **GET analytics/dashboard** for Progress, and **GET/POST reaction-sessions** for saved reaction results. Staff screens use additional athlete, schedule, and exercise endpoints.

Networking is part of the user experience: screens show loading state, relevant actions are disabled during submission, and failures display an error with a retry or refresh path. A successful write produces a save notice and refreshes the screen. The demo uses an isolated preview API with synthetic team data.

## Required complexity 2: accelerometer reaction exercise

The reaction exercise asks the athlete to hold the phone still while seated. It first averages 20 horizontal accelerometer readings to set a neutral position. Each trial waits a randomized one to three seconds, displays a left or right cue, and measures the time until the phone crosses a fixed horizontal tilt threshold. The cue sequence contains ten trials in each direction. The app records wrong-direction responses and calculates accuracy and the median response time of correct trials. Only a completed 20-trial round is submitted to the API.

This is an integrated use of Android hardware. The recorded demo shows a full round and the saved result in athlete Progress. The result is presented as training history, not as a clinical measurement or a prediction of swimming-start performance.

<div class="figure-grid single">
  <figure><img src="screenshots/project-report/reaction-italian.png" alt="Italian reaction training instructions"><figcaption>Figure 3. Italian instructions before beginning a reaction round.</figcaption></figure>
</div>

## Authentication and localization

Login accepts email and password through Firebase Authentication. The optional Remember Credentials switch restores saved fields on the device; those values are encrypted with a key held by Android Keystore before DataStore persistence. Firebase also restores an existing signed-in session. Sign Up asks for the password twice and rejects mismatches before creating an account. Registration checks that the email has an unused invitation associated with an active SwimTrack profile. After registration, the user can sign in and reach the athlete Home screen.

<div class="figure-grid">
  <figure><img src="screenshots/project-report/signup-validation.png" alt="Sign-up screen showing password mismatch error"><figcaption>Figure 4. Sign Up rejects passwords that do not match.</figcaption></figure>
  <figure><img src="screenshots/project-report/signup-complete.png" alt="Athlete Home after invited registration and sign-in"><figcaption>Figure 5. The invited account reaches Today after registration and sign-in.</figcaption></figure>
</div>

The app supplies English and Italian Android string resources. The recorded language sequence shows the same athlete screen as **Today** and **Oggi**, then **Progressi** and the Italian **Allenamento di reazione** instructions, before returning to English. Server-authored content can retain the language in which it was entered. Some less-used interface labels still need a final localization pass; these screenshots document the demonstrated paths.

## Implementation and verification

Jetpack Compose renders the interface. ViewModels expose screen state through Kotlin StateFlow and coroutines; repository classes map API responses to app models. The adaptive layout uses one APK for phone and tablet screens. The reaction flow has separate sensor and scoring logic, keeping the trial rules independent of screen rendering.

The project was built and exercised on Android emulators. The main walkthrough verifies athlete wellness and practice submissions followed by coach-side readback, a completed reaction round and saved history, and sign-out/sign-in. A separate short recording shows invited registration with password mismatch validation and the English-to-Italian-to-English language change. These demonstrations do not establish that every staff mutation or device model was tested. The app needs a network connection for SwimTrack records, and coach reaction-history display is not currently part of the staff interface.

## AI usage

I used AI as a guide to port selected views already present in my SwimTrack TypeScript and JavaScript web client into Kotlin and Jetpack Compose for Android.

## Conclusion

The next step is to bring more SwimTrack web features into the Android app, including the ability to create unique forms.
