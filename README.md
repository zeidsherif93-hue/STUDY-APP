# STUDY-APP — مذاكرتي الذكية

Android study companion built with Kotlin and Jetpack Compose.

## Implemented in the current source
- Arabic home navigation for Focus, Smart Study, and Settings.
- Focus countdown with configurable study/rest duration, continuous mode, round count, explicit choices after each period, and automatic session completion. The timer uses an absolute deadline and restores the remaining time and current phase after the app process is recreated.
- Focus configuration and selected app allowlist are saved locally. Pausing or ending a focus period turns off the active guard.
- One-time first-entry guidance for each main section.
- Optional click-tone feedback, with a persisted sound toggle.
- Scheduled Android focus-end notifications using AlarmManager, so the alert can fire while the app is in the background; Android 13+ notification permission is requested explicitly.
- User-selectable notification sound from device audio files; the selected sound is applied to a dedicated Android notification channel.
- Live indication of whether the Accessibility focus guard is enabled.
- Last selected PDF URI and study preferences are saved for reopening.
- Persistent theme, sound-toggle, and alert-toggle preferences.
- A local written-response area for PDF lessons; typed answers and the student's reference answer/rubric are saved per lesson. A transparent keyword-coverage indicator compares the student's response with the supplied model answer and lists missing key terms; it is not semantic grading.
- Essay answer photo capture from the camera on Android 10+ or selection from the gallery, with each image saved per PDF lesson and previewed at bounded resolution. An offline Tesseract Arabic OCR model attempts to extract text on-device; the student can review/edit the recognized text before comparing it with the model answer. Handwriting recognition is approximate and must be checked.
- Focus timer state and deadline restoration are covered by pure JVM tests; essay-photo sampling limits are also covered by JVM tests.
- Basic adaptive practice: difficulty changes the number of answer choices, and the next level adjusts based on the previous quiz score. Per-PDF, per-lesson attempt counts, latest scores, and best scores are saved locally; the selected lesson is restored when reopening a PDF. Simple Arabic commands can change difficulty and question counts.
- Daily focus-minute totals stored on-device.
- JVM unit tests for paragraph splitting, practice-question invariants, and focus-clock deadline/remaining-time calculations; CI runs tests before assembling the APK.
- User-selected allowed apps, persisted locally, with an AccessibilityService-based interruption screen for apps outside the allowlist.
- Local PDF text extraction using PDFBox-Android.
- PDF text extraction normalizes wrapped lines, removes common line-break hyphenation, preserves paragraph breaks, and segments content into bounded lesson groups even when PDFs provide no blank paragraph breaks; simple cloze-style multiple-choice practice is generated from the extracted text.
- Answer feedback and a source-text explanation after each practice question.
- Smart Study now opens a curriculum-first question bank: first-entry grade selection, saved education system and track, and later changes from Settings.
- Study selection is restricted to the requested sixth-secondary display label, with General Secondary and Azhar systems only. General-secondary question-bank content is mapped from the existing Egyptian third-secondary dataset. Azhar subjects are selectable, but Azhar-specific question banks must be added and checked against official Azhar books before being presented as available. The Azhar first-secondary common-course list and the second/third-secondary science/literary split were aligned to the official Azhar student portal for 2026/2027; annual plans still require review before claiming complete curriculum coverage.
- Question-bank model supports multiple-choice answer keys, explanations, essay model answers, alternative solution approaches, marking rubrics, and source/year labels.
- Students can submit a handwritten answer photo from the gallery; the existing on-device Arabic OCR extracts text for review before the preliminary essay coverage indicator.
- Current starter content is deliberately labelled as original practice. It is not presented as official past-paper material. The target is 70 MCQ + 30 written questions per supported general-secondary subject. Common subjects are intended to share one bank across streams; stream-specific subjects have separate banks. The current starter dataset is only a small initial sample and does not yet meet that target.

## Curriculum references
- Official Azhar Sector student portal and 2026/2027 study-plan area: https://mtrl.azhar.gov.eg/education/index.htm
- The catalog is a navigation map, not a substitute for checking each current official subject plan and book edition.

## Important limitations
- The focus guard depends on the user explicitly enabling Android Accessibility access. It is not tamper-proof and can be disabled in system settings. The service listens for app-window changes and does not read screen contents. Some system screens and launchers remain accessible by design.
- PDF extraction works only when the PDF contains extractable text. Scanned/image-only PDFs need OCR, which is not implemented.
- The legacy PDF question generator remains in source but is no longer the entry screen for Smart Study. The new curriculum bank is currently a foundation with a small starter sample, not a completed 100-question-per-subject library. Difficulty adapts only the number of answer choices and uses the last quiz score; it is not a full adaptive tutor. It does not guarantee pedagogically valid distractors or curriculum coverage. Grade and term selectors do not validate that a selected PDF matches a curriculum.
- The OCR model is optimized for general Arabic text, not guaranteed handwriting recognition. It may misread handwritten answers; students must review/edit extracted text. The essay score is a keyword-coverage indicator against the student-provided model answer, not semantic understanding or an official exam mark.
- No hosted AI service, paid API, or account activation is required. Study sessions, question-bank practice, OCR, and saved progress operate on-device. Network access is used by the optional GitHub Releases update checker; the curriculum catalog is an initial map and requires ongoing verification against each official annual curriculum.
- A branded first-launch welcome screen and first-entry guidance for each main section are included; this is not a full animated tour.
- Notification delivery and sound still depend on Android notification permission, notification-channel settings, device sound mode, and OEM battery policies. The alarm uses Android's idle-compatible inexact scheduling rather than privileged exact-alarm access.
- No production signing key is stored in this repository. CI uses a private keystore only when all four GitHub Actions secrets are configured (`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`); otherwise the release variant is signed with the CI debug certificate for personal testing.
- CI verifies unit tests and APK signatures. Physical-device testing on multiple Android models has not been performed.

## Build
Open with Android Studio or run:

```bash
gradle assembleDebug
```

Application version: `0.9.11` (versionCode 20)
Application ID: `com.elitepath.study`
Minimum Android: API 26
Target Android: API 35


### Release signing note
The workflow requires the permanent release keystore secrets for release builds and fails rather than silently signing a release with a temporary debug key. A normal push builds and uploads the APK as a workflow artifact. The owner can use the in-app release-management link to open the GitHub Actions workflow and choose `publish`, `rollback`, or `withdraw`. Publishing creates a public GitHub Release that the app's update checker reads. Rollback rebuilds a selected stable source as a new higher `versionCode`, allowing Android to install it over an already-installed faulty update. Withdrawal removes the defective release from downloads; it cannot remotely uninstall an APK already installed on a student's device. GitHub public repository/release hosting and the included Actions usage are intended to use the free tier; GitHub account limits and policies still apply. Owner authentication stays in GitHub and no admin token is embedded in the APK.
