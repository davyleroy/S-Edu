# S-Edu

S-Edu is a small Android gradebook for teachers. It lets you keep classes and
marks on the device, find students by ID, use the camera to read an ID card,
edit or delete recorded marks, and export a class report as CSV.

## Build and test

Open this directory in Android Studio, or use a local Gradle installation with
an Android SDK:

```sh
gradle testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Using the app

Choose or add a class, enter a student ID (or scan a card and confirm the OCR
suggestion), then enter an assessment and score. Tap a saved mark to edit or
delete it. Export CSV to choose a save location; Google Drive can be selected
from Android's document picker when it is installed and signed in.

Classes and marks are stored locally in the app's private storage. This MVP
does not provide teacher sign-in, multi-device synchronization, or direct
Google Classroom integration. Google Drive export uses the Android file picker
and does not require the app to handle Google credentials.
