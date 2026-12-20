# Say It

Current source version: **1.4.1**. The latest published release is **1.3.0**. See the [changelog](CHANGELOG.md). Say It uses Semantic Versioning (`MAJOR.MINOR.PATCH`).

Say It is a free, offline-friendly communication app for people who find speaking difficult. English and Mexican Spanish are built in; optional small language packs add starter phrases in more languages. Browse, search, and tap large phrase cards to display or speak messages when your device supports speech. Save favorites, add your own phrases, and print cards for use anywhere.

The project is an Android application built to make everyday communication more accessible and customizable.

## Download

Download [Say It 1.3.0](https://github.com/39ue9dire/sayit/releases/download/v1.3.0/sayit_1.3.0.apk) for Android 6.0 or newer, or read the [release notes](https://github.com/39ue9dire/sayit/releases/tag/v1.3.0).

## Features

- 80+ built-in phrases in English and Spanish, organized into categories
- Large flashcards with swipe and arrow navigation, animated transitions, and wraparound browsing
- Search phrases in either language; Spanish accents are optional in searches
- Save favorite phrases for quick access
- Add personal phrases with English and Spanish translations; they are saved on the device
- Optional text-to-speech using Android's installed speech voices
- Choose whether tapping a card speaks immediately; an explicit Speak button is always available
- Adjust speech speed from slower to faster, saved on the device
- Download small starter phrase packs for Mandarin, Hindi, Arabic, French, Bengali, and Portuguese; use installed packs offline
- Choose a main phrase language and an optional second language, independently from the app interface language
- New language pack wording is marked as draft until reviewed by fluent speakers
- Copy the current phrase with one tap
- Increase on-screen text size using the header control
- Back up and restore custom phrases and saved favorites as a portable JSON file
- Build a message from reusable bilingual cards, then undo, clear, speak, or copy it
- Print bilingual communication cards using Android's print service
- Read the creator's faith and service note on the About screen
- Offline access to the board and saved phrases

## Build and run

1. Install Android Studio and the Android SDK Platform 37.
2. Open this project in Android Studio and allow Gradle to sync.
3. Run the `app` configuration on an emulator or Android device.

To build a debug APK from the command line:

```bash
./gradlew assembleDebug
```

On Windows, use:

```powershell
.\gradlew.bat assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

The app supports Android 6.0 (API 23) and later. The first build may need an internet connection to download Android build dependencies. The communication board itself works offline. Speech availability depends on the voices installed on the device.

## Privacy

Say It does not require an account. The selected interface and phrase languages, downloaded phrase packs, larger-text preference, speech-on-tap choice, speech speed, favorite phrases, and custom phrases are stored locally on the device. Downloading a language pack needs an internet connection; installed packs work offline. Speech depends on the voices installed on the device.

## Project details

- Application ID: `com.pablorobalino.sayit`
- Language: Java
- UI: Android Views with Material Components
- Phrase, language, and favorite settings: Android SharedPreferences
- Printing: Android Print Framework

## Assets and credits

- The app uses Google Material Symbols Rounded for its interface icons. The included font license is at `app/src/main/assets/fonts/MATERIAL_SYMBOLS_LICENSE.txt`.
- The Say It logo and creator signature are original project assets in `assets/`.
- Creator: [Pablo Robalino](https://pablorobalino.com)

## License

No license has been selected for the Say It source code yet. Until a project license is added, the code is not granted for reuse under an open-source license. The bundled Material Symbols font is separately covered by its included license.


