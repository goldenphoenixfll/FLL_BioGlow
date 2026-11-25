# Stinknet Trail Quest

Golden Phoenix 61064 · Android demo · Report, clean, and review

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
illustration. For a camera capture, the app runs a demo classifier on the phone and displays a photo suggestion. The ranger makes the review decision. See the [demo model notes](docs/stinknet-model.md) for the training data and holdout results.
The most recent report remains available under **Latest saved sighting**.

## Find and check in at the demo station

1. Open **Trail** on the report screen, or choose **Find the station** below a saved sighting.
2. Follow the illustrated route on the offline demo map.
3. Open **Scan station QR** and scan the [printable Demo Boot Brush sign](docs/demo-boot-brush-qr.pdf).
4. Verify **Clean your boots** opens with **Station QR scanned**. Try an unrelated QR code to verify that it is rejected while the camera continues scanning. Then aim at the station sign again. Use **Retry** if the camera or scanner reports an error.
5. For the camera-free path, enable **Rehearsal mode** on the report screen, then choose **Use demo station** on the trail screen. The resulting instructions show **Demo station · Rehearsal**.

6. Brush both soles over the tray and tap **I cleaned my boots**. Confirm the screen shows **Cleaning recorded · Self-reported**. Returning from review to the same check-in retains the receipt. A new scan or demo station selection starts a new check-in.
7. Choose **Open ranger review** and check the list for coordinates and a thumbnail for each camera photo. Tap the original sighting for its photo, coordinates, and source labels. Choose **Verify sighting** or **Needs follow-up**. Return to the list to see the updated badge. Reopen the app and select **Review** to confirm that the decision persists.

The station QR contains an in-app station ID. Scan it at the station to open the cleaning workflow. The map is a demo illustration. A real station directory and external directions would require verified station coordinates.

The top-level **Trail** action supports cleaning without a sighting. Opening the trail from **Find the station** on a saved sighting associates its ID with the cleaning. Both flows work locally. Use airplane mode and Rehearsal mode to practice without camera or location permissions.

## Build and run the instrumented check

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

The instrumentation test exercises required inputs, saves a uniquely labeled
rehearsal report, records a cleaning, and changes the review decision.
The installable debug APK is built at `app/build/outputs/apk/debug/app-debug.apk`.

To install the APK on an attached emulator or developer-enabled Android device,
run `adb install -r app/build/outputs/apk/debug/app-debug.apk` and open
**Stinknet Trail Quest** from the launcher.
