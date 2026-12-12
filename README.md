# STUDY-APP — مذاكرتي الذكية

Android study companion built with Kotlin and Jetpack Compose.

## Implemented in the current source
- Arabic home navigation for Focus, Smart Study, and Settings.
- AI tutor chat embedded in Smart Study, connected through a separate Vercel server endpoint to Vercel AI Gateway using GPT-4o mini. The server keeps gateway authentication off the Android client and can include the selected extracted PDF lesson as context.
- Focus countdown with configurable study/rest duration, continuous mode, round count, explicit choices after each period, and automatic session completion. The timer uses an absolute deadline and restores the remaining time and current phase after the app process is recreated.
- Focus configuration and selected app allowlist are saved locally. Pausing or ending a focus period turns off the active guard.
- One-time first-entry guidance for each main section.
- Optional click-tone feedback, with a persisted sound toggle.
- Optional Android notifications when a focus period ends, with a runtime permission prompt on Android 13+.
- Live indication of whether the Accessibility focus guard is enabled.
- Last selected PDF URI and study preferences are saved for reopening.
- Persistent theme, sound-toggle, and alert-toggle preferences.
- A local written-response area for PDF lessons; typed answers are auto-saved per PDF lesson and remain available when switching between lessons. A transparent local keyword-coverage check highlights reference terms that were not found in the typed answer; it is not semantic AI grading.
- Essay answer photo capture from the camera on Android 10+ or selection from the gallery/document picker, with each image saved per PDF lesson and an in-app preview decoded at a bounded resolution to reduce memory use. This is image intake only; it does not perform OCR or grading.
- Focus timer state and deadline restoration are covered by pure JVM tests; essay-photo sampling limits are also covered by JVM tests.
- Basic adaptive practice: difficulty changes the number of answer choices, and the next level adjusts based on the previous quiz score. Per-PDF, per-lesson attempt counts, latest scores, and best scores are saved locally; the selected lesson is restored when reopening a PDF. Simple Arabic commands can change difficulty and question counts.
- Daily focus-minute totals stored on-device.
- JVM unit tests for paragraph splitting, practice-question invariants, and focus-clock deadline/remaining-time calculations; CI runs tests before assembling the APK.
- User-selected allowed apps, persisted locally, with an AccessibilityService-based interruption screen for apps outside the allowlist.
- Local PDF text extraction using PDFBox-Android.
- PDF text extraction normalizes wrapped lines, removes common line-break hyphenation, preserves paragraph breaks, and segments content into bounded lesson groups even when PDFs provide no blank paragraph breaks; simple cloze-style multiple-choice practice is generated from the extracted text.
- Answer feedback and a source-text explanation after each practice question.
- Grade selector covering primary, preparatory, and secondary levels.

## Important limitations
- The focus guard depends on the user explicitly enabling Android Accessibility access. It is not tamper-proof and can be disabled in system settings. The service listens for app-window changes and does not read screen contents. Some system screens and launchers remain accessible by design.
- PDF extraction works only when the PDF contains extractable text. Scanned/image-only PDFs need OCR, which is not implemented.
- The current question generator is a lightweight local cloze exercise generator, not an AI model. Difficulty adapts only the number of answer choices and uses the last quiz score; it is not a full adaptive tutor. It does not guarantee pedagogically valid distractors or curriculum coverage. Grade and term selectors do not validate that a selected PDF matches a curriculum.
- Essay handwriting/photo OCR and automated grading are not implemented. The app can capture, attach, persist, and preview a photo of handwritten work. Typed answers can receive a local keyword-coverage report only; this does not understand meaning, verify correctness, or grade handwriting.
- The AI tutor chat is connected to a hosted backend, but a successful end-to-end model response from the Android app has not yet been verified. AI is not currently used to generate the local MCQs, interpret handwriting photos, OCR scanned PDFs, or semantically grade essays. Grade/term selection is organizational; the local question generator does not understand the curriculum.
- The onboarding guidance is brief first-entry text, not a full animated tour.
- Multiple languages, actual audio effects, and scheduled notifications are not implemented; the sound and alert settings are preference toggles only.
- No production signing key is stored in this repository. The Gradle release signing configuration and CI workflow now accept a private keystore through GitHub Actions secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`). Until those secrets are configured, CI produces only a debug APK.
- CI debug builds are development artifacts, not a final production release. A signed release artifact is produced only after the owner configures the required signing secrets. No physical-device QA has been claimed.

## Build
Open with Android Studio or run:

```bash
gradle assembleDebug
```

Application version: `0.8.0` (versionCode 8)
Application ID: `com.elitepath.study`
Minimum Android: API 26
Target Android: API 35


### Release signing note
The workflow always builds and verifies an installable release-variant APK. If all four `RELEASE_*` GitHub Actions secrets are configured, it uses the private release keystore; otherwise it uses the CI debug certificate for personal testing only. A debug-certificate APK is not suitable for Play Store distribution and is not a stable signing identity for future app updates.
