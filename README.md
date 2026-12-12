# STUDY-APP — مذاكرتي الذكية

Android study companion built with Kotlin and Jetpack Compose.

## Implemented in the current source
- Arabic home navigation for Focus, Smart Study, and Settings.
- Focus countdown with configurable study/rest duration, continuous mode, round count, and automatic end-of-session behavior.
- User-selected allowed apps, persisted locally, with an AccessibilityService-based interruption screen for apps outside the allowlist.
- Local PDF text extraction using PDFBox-Android.
- Basic text segmentation and simple cloze-style multiple-choice practice generated from extracted PDF text.
- Answer feedback and a source-text explanation after each practice question.
- Grade selector covering primary, preparatory, and secondary levels.

## Important limitations
- The focus guard depends on the user explicitly enabling Android Accessibility access. It is not tamper-proof and can be disabled in system settings. The service listens for app-window changes and does not read screen contents.
- PDF extraction works only when the PDF contains extractable text. Scanned/image-only PDFs need OCR, which is not implemented.
- The current question generator is a lightweight local cloze exercise generator, not an AI model. It does not guarantee pedagogically valid distractors or curriculum coverage.
- Essay handwriting/photo assessment, OCR, adaptive AI tutoring, AI backend, multilingual UI, onboarding tour, notifications, sound effects, and full lesson/chapter understanding are not implemented yet.
- No production signing key is stored in this repository. A final installable release requires a private signing key supplied securely by the app owner.
- CI debug builds are development artifacts, not a final production release. No physical-device QA has been claimed.

## Build
Open with Android Studio or run:

```bash
gradle assembleDebug
```

Application ID: `com.elitepath.study`
Minimum Android: API 26
Target Android: API 35
