# LexiFlow for Android

A premium-style, offline-first multilingual vocabulary flashcard MVP.

## Implemented
- Native Android app using Kotlin + Jetpack Compose
- Local Room database
- Multilingual source/target language fields (free text)
- Vocabulary cards with translation, definition, example, and deck
- Review flow with Again / Hard / Good / Easy
- Anki-inspired interval/ease scheduling plus five Leitner boxes
- Today, Decks, and Progress screens
- GitHub Actions workflow to build a debug APK

## Build an APK
Requirements: Android Studio (or Android SDK), JDK 17, Gradle 8.9+.

1. Open this folder in Android Studio.
2. Allow Gradle sync and install Android SDK 35 if prompted.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Alternatively, push this project to a GitHub repository and run the
**Build Android APK** workflow. Download the `LexiFlow-debug-apk` artifact.

## Important MVP notes
- This is a starter release, not a feature-complete Anki replacement.
- The scheduler is a simple Anki-inspired SM-2 variant combined with Leitner boxes,
  not a claim of exact Anki algorithm compatibility.
- Language fields accept any language name. Audio/TTS, CSV import/export,
  media attachments, cloud sync, advanced filtered decks, and editable templates
  are planned next.
- The debug APK from this workflow is for testing. A Play Store release needs
  a signed release build and privacy/data-safety review.
