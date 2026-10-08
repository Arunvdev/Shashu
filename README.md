# Shashu Daily Exercise
# Shashu Daily Exercise — Complete App Write-Up

## 1. App Overview

**Shashu Daily Exercise** is an offline Android application designed to guide an elderly user through a simple **morning and evening mobility/exercise routine**.

The short launcher name can be **Shashu**, while the full name **Shashu Daily Exercise** should appear on the splash/loading screen and within the application.

The app is intentionally different from a conventional gym or fitness tracker. It should feel like a **calm guided daily health routine**: simple for the person performing the exercises, while providing a more detailed, protected Admin section for configuring exercises, images, videos and workout settings.

The primary user is an elderly person, so usability, large controls, readability, reliability and minimal complexity are higher priorities than advanced fitness metrics. The original requirements specifically call for gentle exercise, simple navigation, large text and touch targets, and a guided rather than checklist-style experience. Pasted text

---

## 2. Platform and Technical Direction

The application should be a **native Android application**, compatible with **Android 13 and later**, while ideally retaining support for somewhat older Android versions where practical.

The intended technology stack is **Kotlin, Jetpack Compose and Material 3**, using Android-native components. Room is used for structured local data, DataStore for lightweight preferences, Android BiometricPrompt for authentication, and Media3/ExoPlayer for exercise video playback. The core application is designed to function **completely offline**, without Firebase, cloud login, a backend server or permanent internet connectivity. Pasted text

The application should work correctly in both **portrait orientation and wide/landscape orientation**. Portrait remains the most important mode for everyday use, but on wider screens the layout should make better use of horizontal space instead of simply stretching the portrait interface.

---

## 3. User and Admin Model

The app essentially has one exercise profile — the person performing the routine — and one protected **Admin Mode**.

During first-time setup, the user creates the exercise profile by entering a **name, age and optional profile photograph**. The profile belongs to the person performing the workouts.

Admin is not a separate online account and does not require a username/password database. Instead, Admin functions are protected by the phone's existing **fingerprint, biometric or device PIN/password/pattern** using Android's BiometricPrompt.

This keeps the normal workout experience very simple while protecting exercise configuration from accidental modification. Admin should not be a normal bottom-navigation destination; it is accessed through Profile/Settings and requires authentication again before editing. Pasted text

---

## 4. First-Time Setup

On first launch, the app should show a clean onboarding process.

The user enters her name and age and may choose a profile photograph. A short safety message is shown during onboarding, advising her to exercise only within a comfortable range and stop if she experiences symptoms such as sharp pain, dizziness, chest discomfort, unusual breathlessness or worsening swelling. This warning should not be repeatedly displayed during every workout. Pasted text

After the profile is created, system authentication can be enabled.

The first-time Admin setup should also allow the administrator to review the preconfigured Morning and Evening routines before normal use begins. Every seeded exercise can later be changed from Admin without rebuilding the APK.

---

## 5. Main Navigation

The normal user-facing navigation consists of:

**Home | History | Profile**

The Home screen is where the daily routine is started.

History provides past workout information and simple progress statistics.

Profile provides profile editing, authentication/security settings, app information and entry into Admin.

The Admin area remains intentionally separate from the mother's normal workflow. Pasted text

---

## 6. Home Screen

The Home screen should begin with a friendly greeting using the configured name, for example:

**Good morning, Amma**

The current date is displayed prominently, followed by the monthly calendar.

Below the calendar is the **Today's Workout** area showing Morning and Evening status.

A typical state could be:

**Morning Exercise — Completed ✓**

**Evening Exercise — Start Workout**

The overall layout should use Material 3 cards, generous spacing, large labels and large buttons. Important actions should use text such as **Start Morning Workout** or **Complete Exercise**, rather than relying on small icons. Pasted text

---

## 7. Calendar Logic

The calendar gives a quick visual summary of daily exercise completion.

The final agreed colour logic is:

**Red** means neither Morning nor Evening has been completed.

**Yellow / Amber** means exactly one session has been completed.

**Green** means both Morning and Evening sessions have been completed.

Today's date should additionally have a clear border or other visual marker so the user can identify it regardless of its red/yellow/green status.

When a historical date is selected, the app should display the Morning and Evening completion state, completion times and exercises performed that day.

Normal users should not casually edit historical completion records.

---

## 8. Morning and Evening Dependency

The **Morning routine must be completed before the Evening routine becomes available**.

At the start of the day:

Morning → **Start Morning Workout**

Evening → **Locked**

The Evening card should explain:

**Complete your morning routine first.**

After Morning is completed, Evening automatically unlocks.

After both sessions are completed, Home should display a clear success state such as:

**Today's Workout Complete ✓**

and the calendar date becomes green. Pasted text

---

## 9. Guided Workout Experience

A workout is not presented as a checklist.

It is a **sequential guided exercise player**.

When Morning or Evening starts, the screen displays one exercise at a time:

**Morning Workout**

**Exercise 3 of 10**

**Seated Marching**

Video or image

**10 each leg**

**Why this helps**

Explanation

**Complete Exercise**

The user performs the exercise and taps **Complete Exercise**.

The exercise is saved as completed and the app automatically advances to the next active exercise.

Previous navigation can be available where useful, but the main interaction should remain very simple.

At the final active exercise, the app completes the session automatically after **Complete Exercise** is pressed. Pasted text

Importantly, the number of exercises is **dynamic**.

If the administrator has only four active Morning exercises, the player should display:

1 of 4  
2 of 4  
3 of 4  
4 of 4

After completing exercise 4, the app shows:

**Morning Session Complete!**

It should never assume that Morning permanently contains ten exercises or Evening permanently contains seven.

---

## 10. Exercise Video Behaviour

Each exercise can have an Admin-configured video.

When an exercise opens and a video exists, the video should be **immediately visible and automatically begin playing**.

The user should be able to pause, replay and resume it. Full-screen playback can also be supported.

When **Complete Exercise** is pressed, playback ends and the next exercise is loaded. If that next exercise also has a video, that video begins automatically.

Audio behaviour should remain unobtrusive; autoplay should not result in unexpectedly loud or annoying playback.

If an exercise has no video but has an image, the image is shown.

If neither video nor image is configured, a clean exercise placeholder is displayed. Pasted text

---

## 11. Video and Image Storage

Exercise media selected by Admin should **not depend permanently on the original Gallery/File Picker path**.

When a video or image is selected, the application should copy it into **Shashu's private internal application storage** and save the resulting local file path against the exercise.

This means the configured media continues to work after app restarts, phone reboots and picker permission changes.

The copied video is normally **not visible in Gallery, Photos or ordinary file-management applications**, because it resides inside the app's private sandbox.

If the original source video is later deleted or moved, Shashu's copied version should still work.

Uninstalling Shashu naturally removes this private media together with the application's local data.

When an image/video is replaced or removed, the application should also delete the old unused private copy to prevent unnecessary storage accumulation. The specification explicitly recommends persistent local/app-private media storage rather than relying solely on temporary picker permissions. Pasted text

---

## 12. Initial Exercise Programme

The application is initially populated with the following routine:

| Session | Exercise | Repetitions / Duration | Purpose |
|---|---|---|---|
| Morning | Ankle Pumps | 20 each foot | Improves circulation and helps with leg swelling |
| Morning | Ankle Circles | 10 each direction | Maintains ankle mobility and reduces stiffness |
| Morning | Seated Marching | 10 each leg | Improves hip and leg mobility |
| Morning | Seated Knee Extension | 8–10 each leg | Strengthens thigh muscles that support the knee |
| Morning | **Seated Heel Raises** | 15 reps | Activates calf muscles and supports circulation |
| Morning | Seated Toe Raises | 15 reps | Strengthens lower-leg muscles and ankle control |
| Morning | Elbow Bend & Straighten | 10 each arm | Maintains arm and elbow mobility |
| Morning | Gentle Forward Arm Raise | 8–10 reps | Maintains shoulder mobility |
| Morning | Hand Open & Close | 15–20 reps | Maintains hand/finger mobility |
| Morning | Easy Walking | 5–10 minutes | General mobility, cardiovascular activity and circulation |
| Evening | Easy Walking | 5–10 minutes | Keeps the body active and improves circulation |
| Evening | Sit-to-Stand from Chair | 5–10 reps | Strengthens thighs, hips and glutes and supports daily mobility |
| Evening | Standing Heel Raises | 10–15 reps | Strengthens calves and supports circulation |
| Evening | **Standing Side Leg Raise** | 8–10 each side | Strengthens hip muscles and improves walking stability |
| Evening | Standing Backward Leg Raise | 8–10 each leg | Strengthens hips and glutes |
| Evening | Supported Standing Balance | 20–30 seconds × 2 | Improves balance and helps reduce fall risk |
| Evening | **Ankle Pumps with Legs Elevated** | 20 each foot | Helps circulation and swelling after the day's activity |

These are the initial values only. Admin is free to change the routine later. Exercise

---

## 13. Admin Exercise Management

Admin should provide full data-driven exercise management.

An exercise contains its name, Morning/Evening session, order/sequence, repetitions and/or duration, purpose, optional instructions, image, video and Active/Inactive state.

Admin can:

add new exercises, modify existing exercises, move exercises between Morning and Evening, alter repetitions/duration and explanations, add/change/remove images and videos, reorder exercises, deactivate exercises and delete exercises.

Changes apply to future workouts immediately.

Deleting an exercise should ideally be implemented internally as a soft delete/inactive record where appropriate so that historical workout data remains understandable. Pasted text

---

## 14. Workout History Preservation

Workout history should not rely exclusively on the current Exercise record.

When a workout is performed, the application saves a **snapshot** of important exercise information such as exercise name, repetitions and purpose.

Therefore, if Admin later renames or removes an exercise, an old workout still accurately shows what was performed at that time.

This is particularly important because the exercise programme is intentionally editable. Pasted text

---

## 15. Interrupted Workouts

Workout progress must survive accidental app exits.

For example, if exercises 1–3 have been completed and the app is closed while exercise 4 is pending, reopening the app should offer:

**Continue Morning Workout?**

**Continue**

**Restart Workout**

Continue resumes from the next incomplete exercise.

Restart requires confirmation before existing progress is cleared. Pasted text

---

## 16. History and Progress

The History screen provides a monthly view and lets the user select any previous date.

For each day it should show Morning and Evening status, completion times and exercises completed.

Simple weekly information can also be displayed, for example:

Morning workouts completed: 5/7

Evening workouts completed: 4/7

Total completed sessions: 9

The app should avoid complicated calorie calculations or competitive fitness mechanics. The purpose is consistency and mobility, not competition. Pasted text

---

## 17. Notifications

Shashu should provide two daily **pending-workout reminders**.

At approximately **10:00 AM**, the app checks whether the Morning routine is completed.

If Morning is still pending, it sends a notification reminding the user to complete the Morning session.

If Morning has already been completed, no unnecessary Morning reminder should be shown.

At approximately **9:00 PM**, the application checks Evening status.

If Evening is incomplete, an Evening reminder is displayed.

If both sessions are already complete, no pending reminder should be generated.

Android 13+ notification permission must be handled correctly.

Reminder scheduling should survive device reboot and ideally also be restored after app updates, time changes or timezone changes.

---

## 18. Authentication and Security

The application should use Android's system authentication.

Supported methods depend on the device and can include:

Fingerprint  
Face/biometric where supported  
Device PIN  
Password  
Pattern

No custom numeric PIN database is required.

Authentication can be used on app launch if enabled.

Admin should always be capable of requiring a separate authentication check before exercise configuration is opened. Pasted text

---

## 19. Data Storage

Structured data such as exercises, workout sessions and completion records are stored locally using **Room**.

Simple profile/preferences/security settings can use **DataStore**.

Images and videos are stored as physical files in private application storage.

The application should not recreate its seed data every time it launches. The 17 default exercises are inserted only on initial database creation.

All Admin changes must survive app restart and device reboot.

Normal APK upgrades should preserve existing user data whenever the database schema remains compatible. Pasted text

---

## 20. Offline Behaviour

The following functionality must work without internet access:

authentication, profile, Home, calendar, Morning and Evening workouts, exercise images, exercise videos, History, Admin configuration and workout persistence.

The application should therefore remain fully usable in airplane mode after installation. Pasted text

---

## 21. Accessibility and Elderly-Friendly Design

The main screens should prioritise:

large readable text, high contrast, comfortable spacing, large touch targets, descriptive button labels, uncomplicated navigation and minimal clutter.

Important actions should not depend on icon-only controls.

The Workout screen should minimise scrolling as much as possible. Video/image, repetitions, reason for the exercise and **Complete Exercise** should ideally be visible together on ordinary phone screens.

In landscape mode, the video/image can occupy one side of the screen while exercise information and controls use the other side.

---

## 22. Session Completion Logic

A session is complete when **every active exercise belonging to that session has been marked complete**.

Inactive or deleted exercises are not counted.

Therefore session totals automatically adapt when Admin changes the programme.

For example, if Morning originally had ten exercises but six have been deactivated, Morning becomes a four-exercise workout.

After all four are completed:

**Morning Session Complete!**

The completion timestamp is stored, Home updates immediately and Evening unlocks.

---

## 23. Calendar Status Logic

The final logic used throughout Home and History should be:

**0 completed sessions → RED**

**1 completed session → YELLOW / AMBER**

**2 completed sessions → GREEN**

This differs slightly from the original document, which suggested grey for no completion; the final agreed requirement is **red**.

The calendar legend should therefore describe the states as something like:

**None | One | Both**

rather than assuming yellow specifically means Morning.

---

## 24. App Completion State

After the last exercise, the user should receive a clear positive completion screen.

For Morning:

**Morning Session Complete!**

A success icon or subtle animation can appear.

It can show the number of exercises completed and total elapsed time, followed by a large **Return Home** button.

Evening should behave similarly.

After Evening completion, Home shows:

**Today's Workout Complete ✓**

and today's calendar cell becomes green.

---

## 25. Version 1 Objective

Version 1 should ultimately provide a **real installable Android APK**, together with the complete source project.

The application should be considered ready only after successful build and functional testing of onboarding, profile persistence, biometric authentication, Admin editing, image/video import, video autoplay, sequential workouts, Morning/Evening dependency, interrupted-session recovery, history, notification behaviour, calendar colours, landscape/portrait layout and persistence after restart.

The defining design principle remains:

**Simple for the user. Configurable for Admin. Reliable offline. Clear, safe and visually polished.**
