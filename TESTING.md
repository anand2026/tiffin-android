# Verification record

## Passed locally

- Kotlin/JVM compilation of domain, data, analytics, presenter and shared Compose screens with the locally installed Android Studio compiler and desktop Compose libraries. MainActivity and Android lifecycle wiring were outside this compilation.
- JUnit 4.13.2 ran all 12 tests in TiffinTest.kt. They cover asset validity, duplicate IDs, incomplete menus, error/empty recovery, fresh starts, saved navigation, dismissal, stale offers, duplicate taps, corrupt storage, write failure, year rollover and daylight saving.
- Five independent JVMs used the same on-disk account. Starts one and two had no offer. Start three asserted the automatic offer, saved the trial and exited immediately. Starts four and five retained Plus and rejected Subscribe.
- Desktop Compose pointer events opened Meera’s Rasoi, opened the offer and purchased. Two new presenters loaded the paid account and showed the unlocked menu. The desktop preview is a sequence of rendered states. Small portrait and landscape layouts were also inspected.
- Android Build Tools 35.0.0 AAPT2 compiled and linked the icon, manifest and kitchen asset with the package supplied for standalone resource linking. Python parsed the device script successfully.

## Pending Android verification

Gradle and ADB could not bind local sockets in the build environment. Android Compose artifacts were absent from the cache and dependency downloads were unavailable. No APK, device recording, Android instrumentation result or Android process-death result was produced.

Use an isolated test emulator with USB debugging enabled and adb on PATH. The instrumentation test resets the demo membership. Run it separately from the recording on a fresh installation.

```sh
./gradlew :app:connectedDebugAndroidTest
```

For the recording use a fresh install on an unlocked portrait test emulator with screenrecord support. The script assumes one connected device and Python 3. It checks the first two starts, records launch three, dismisses the offer, opens a kitchen, subscribes, force-stops and verifies paid access after reopening. It limits recording to 85 seconds and saves tiffin-flow.mp4. Review the video for personal notifications before sharing.

```sh
./gradlew :app:installDebug
python3 verify-device.py
```

For OS process death, open the offer from detail, press Home, run `adb shell am kill dev.tiffin.app`, then select the task from Recents. Check that the offer returns over the same kitchen without an extra launch. Repeat after purchase and confirm the menu remains unlocked. Force-stop is a separate fresh-start check.
