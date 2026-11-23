# Stinknet Trail Quest

Golden Phoenix 61064 · Android milestone 1 · Report a sighting

Open this folder in Android Studio using JDK 21 and Android SDK 36. Select the
existing **Medium Phone API 36.0** emulator and run the **app** configuration.
Gradle resolves the first build's dependencies from Google Maven and Maven Central.

## Try the report screen

1. Choose **Take photo**, allow camera access, and capture an image.
2. In the emulator's location controls, set a location. Choose **Use my location**
   and grant foreground location access.
3. Optionally add a note. Tap **Save sighting** and confirm the pending report
   appears under **Latest saved sighting**.
4. Force-stop and relaunch the app. Scroll to **Latest saved sighting** and check
   for the same photo, coordinates, source labels, and note.
5. To try the workflow with simulated inputs, turn on **Rehearsal mode** and
   explicitly select **Use sample photo** and **Use demo location**. Turn off
   Rehearsal mode while drafting to verify that these inputs are cleared.

The device stores reports and camera photos locally. The sample image is an
illustration. **Possible stinknet** is a report category chosen for this app.
This milestone implements the report form and its latest-report receipt.

## Build and run the instrumented check

```sh
./gradlew :app:assembleDebug :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

The instrumentation test exercises required inputs, saves a uniquely labeled
rehearsal report, and checks for the pending report after activity recreation.

## Verification status

The maintainer confirmed that the app runs locally in Android Studio. The
instrumentation command above is available for repeatable verification.
