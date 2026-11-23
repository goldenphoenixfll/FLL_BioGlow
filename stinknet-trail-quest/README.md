# Stinknet Trail Quest

Golden Phoenix 61064 · Android milestone 2 · Find the station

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
The pending report remains available under **Latest saved sighting**.

## Find and check in at the demo station

1. Open **Trail** on the report screen, or choose **Find the station** below a saved sighting.
2. Follow the illustrated route on the offline demo map.
3. Open **Scan station QR** and scan the [printable Demo Boot Brush sign](docs/demo-boot-brush-qr.pdf).
4. Verify **Clean your boots** opens with **Station QR scanned**. Try an unrelated QR code to verify that it is rejected and **Retry** returns to scanning.
5. For the camera-free path, enable **Rehearsal mode** on the report screen, then choose **Use demo station** on the trail screen. The resulting instructions show **Demo station · Rehearsal**.

This milestone ends at station instructions. Cleaning-event logging and ranger review are follow-on features.

## Build and run the instrumented check

```sh
./gradlew :app:assembleDebug :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

The instrumentation test exercises required inputs, saves a uniquely labeled
rehearsal report, checks it after activity recreation, and exercises the trail
and rehearsal station handoff.

## Verification status

The maintainer verified the report screen on the Android emulator. Use the
steps above to exercise the new station and QR paths.
