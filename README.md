# Spotter

A local Android lifting log for nights when you want to get through a workout with minimal phone time. Built in Kotlin with Jetpack Compose, Room and OpenGL ES 3.

![Spotter dashboard, workout and body map with sample data](docs/spotter.png)

## Training

Tap the dumbbell to preview your next session. Pick **Quick** for the first three exercises or choose **Focus mode** during a session to see one movement at a time. Tap a movement picture for a larger reference, cues and an interactive muscle view.

| Day | Main lifts | Full session after ramp-up |
| --- | --- | --- |
| A | Bench press, pull-up, leg press | 19 sets |
| B | Shoulder press, Romanian deadlift, chest-supported row | 21 sets |
| C | Paused bench, pull-up, hack squat | 21 sets |

The first six sessions use two working sets per lift. Finishing a workout with at least one working set advances the rotation. Freestyle workouts and warm-ups alone leave it unchanged. The 20-session challenge has no deadline.

Start with loads appropriate for you. Prefilled numbers are editable examples or prior logs. Use the warm-up guide to rehearse a lift with easy sets. RIR means clean reps left in reserve. When all sets reach the top of the range at the same load, consider a small increase if technique and effort allow. The bench calculator assumes a 20 kg bar and matching pairs down to 1.25 kg.

The bench goal tracks actual weight. Records use the Epley estimate for sets up to 12 reps and exclude warm-ups. Dumbbell weights are per hand. For bodyweight pull-ups, log zero added weight. The anatomical highlights show selected target regions, without measuring activation or recovery.

## Phone features

- In Settings, preview the 4 × 2 and 2 × 2 widget and request home screen placement. Long press it in the launcher to resize. Tap to return to training.
- Rest timers follow each movement. Android can delay or suppress alerts if it suspends the app, stops the process or blocks notifications.
- Workout data lives in Room. Android backup settings may apply. The app has no internet permission. Reference links open in a browser. Export from Settings to share your log as CSV.

## Build

Use Android Studio, a JDK 21 Gradle runtime and Android SDK 36. Minimum device version is Android 13. Set ANDROID_HOME or a local SDK path in local.properties. On Windows run the following in PowerShell.

    .\gradlew.bat testDebugUnitTest assembleDebug
    .\gradlew.bat assembleRelease

The debug variant uses a separate .preview application ID. The release variant preserves the original application ID and version 1 database schema for existing installations. It uses the local debug certificate for personal sideloading. Configure a dedicated release signing key for distribution. Android updates require the original certificate. Uninstalling erases the app data.

## Evidence and limits

The rotation, exercise selection, example loads and ramp-up timing are adjustable programming choices. They have not been tested together as a clinical protocol.

- [ACSM overview of resistance training reviews](https://pubmed.ncbi.nlm.nih.gov/41843416/)
- [Warm-up load and subsequent training performance](https://pubmed.ncbi.nlm.nih.gov/39593476/)
- [Lat pulldown grip width](https://pubmed.ncbi.nlm.nih.gov/24662157/) and [limits of surface EMG for predicting growth](https://pubmed.ncbi.nlm.nih.gov/35006527/)

## Credits

- Exercise library from [free-exercise-db](https://github.com/yuhonas/free-exercise-db). The upstream photos are excluded.
- Start and finish references from [Open Exercise Illustrations](https://github.com/hitmanrepo/open-exercise-illustrations), CC0. There are paired images for all programmed lifts and 98 library entries in total. Some equipment variants share a reference. Other library movements have instructions and a target region where available.
- [Écorché](https://github.com/Charleeh/ecorche) by Charleeh, based on BodyParts3D © The Database Center for Life Science and Z-Anatomy by Gauthier Kervyn. Mesh adaptation, rendered anatomy bust and model views are [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). See [full attribution and changes](app/src/main/assets/anatomy.md).
- DM Sans is bundled under the [SIL Open Font License](app/src/main/assets/DM-OFL.txt).
