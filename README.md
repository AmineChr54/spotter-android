# Spotter

A local Android lifting log for nights when you want to get through a workout with minimal phone time. Built in Kotlin with Jetpack Compose, Room and OpenGL ES 3.

![Spotter dashboard, workout and body map with sample data](docs/spotter.png)

## Training

Tap the dumbbell or Start to begin the suggested workout. Use **Change workout** to preview the exact sets or select a different day. Every workout is planned to take about an hour, warm-up included, and the home screen shows the estimate. Pick **Quick** for the first three exercises and see one movement at a time in **Focus mode**, or tap **Show all** for the full list. Tap a looping movement clip for a larger one, cues and an interactive muscle view. **Video** plays a YouTube Short of the exercise in the app. The guide also names the grip, common mistakes and what to match when your machine looks different. **Skip** drops a lift for today and **Do it later** moves it to the end, for example when the machine is taken.

| Day | Main lifts | Full session after ramp-up |
| --- | --- | --- |
| A · Chest + Legs | Bench press, pull-up, leg press | Up to 17 sets, 55–65 min |
| B · Shoulders + Back | Shoulder press, Romanian deadlift, chest-supported row | Up to 18 sets, 55–65 min |
| C · Chest + Arms | Paused bench, pull-up, hack squat | Up to 17 sets, 55–65 min |

The first six sessions use at most two working sets per lift. Finishing a workout with at least one working set advances the rotation. Freestyle workouts and warm-ups alone leave it unchanged. The 20-session challenge has no deadline.

The next day follows the last completed programmed workout, including Quick sessions. A leads to B, B to C, and C to A, irrespective of the calendar. A resumed workout keeps its original start time.

**Coaching** uses a rule-based estimate for each set. First weights come from the average man's one-rep max on [Strength Level](https://strengthlevel.com/strength-standards), at 80% for a new lifter and then scaled by your own rated sets. A set that is far too light or too heavy moves the next one quickly. Check the starting loads against your equipment and use the warm-up guide to rehearse a lift. Edit the target to record what you actually lifted. RIR means clean reps left in reserve. Feedback is optional. A missed range or a zero-RIR set can lower the next target.

From session seven, Day A has a top set of 4–5 followed by two sets of 6–8 calculated from the actual first set. Day C uses a separate history for paused bench. Reaching the rep ceiling with reps in reserve or confirming the performance on repeat visits can trigger a weight increase. Lower-body volume builds with completed sets. Repeated struggles or a gap of at least three weeks can reduce the target and number of sets. These are adjustable training suggestions, not guaranteed predictions.

The bench calculator assumes a 20 kg bar and matching pairs down to 1.25 kg.

The bench goal tracks actual weight. Records use the Epley estimate for sets up to 12 reps and exclude warm-ups. Dumbbell weights are per hand. For bodyweight pull-ups, log zero added weight. The anatomical highlights show selected target regions, without measuring activation or recovery.

## Phone features

- In Settings, open **Home screen widget** to preview the 4 × 2 and 2 × 2 widget and request home screen placement. Long press it in the launcher to resize. Tap Start to train immediately or tap the background to review the plan. During a workout, the widget shows elapsed time and Resume. Allow notifications for a separate silent gym clock in the notification shade. Finish the workout to stop the clock.
- Track your body weight on the Progress tab. Enter what the scale says, tap what you are wearing, and the app subtracts it. The weights of clothes are estimates you can adjust.
- Tap **Variation** on an exercise to do it with a machine, dumbbells, a bar or another grip. Each version keeps its own log, because loads do not carry over.
- When a set leaves clearly more reps than planned, the next set goes up in weight. Near your expected load that is about 15% at most, far below it up to double.
- Tap a logged set to edit it, or the arrow at the top to undo the last one. **Cancel workout** deletes a running workout. In History, **Clean up** deletes finished workouts and **Correct** changes their sets. A workout can be continued within six hours.
- Rest timers follow each movement and run as a system alarm. When rest ends the phone vibrates for one second and plays one of 15 sounds in connected headphones at alarm volume. It can also say the next set, using the phone's own English voice. Over another app a banner with the next set appears for 20 seconds. **When rest ends** in Settings lets you try it, pick the sound, turn each part off, or let Spotter open itself (beta). Banner and opening need permission to display over other apps. Sound and opening stay off during calls or while the microphone is in use.
- Each set shows last time's result as the number to beat. The home screen counts workouts per week, three keep the streak alive. The bench tile gives a rough date for 100 kg once there is a clear trend.
- An optional ten-second check-in asks for energy, last meal, last coffee and how full the gym is. After eight of them the Progress tab shows what your good days have in common. The muscle map next to it lights up what you trained in the last seven days.
- **Shape** in the body map adjusts the figure with 11 sliders. The values stay on the phone.
- The food estimate on the Progress tab is a small calculator: pick a food, type the grams, see rough calories and protein plus the total. Typical values are bundled and nothing is saved.
- **Best pick** and **Good pick** marks behind Variation come from a [short research review](docs/exercise-research.md).
- **Why this exercise?** gives the reason for each planned lift in a sentence or two, with a link to the study.
- On curls, triceps, side and rear shoulders and leg extensions, the last set goes to 0–1 reps left. All other sets leave at least two reps.
- Each workout opens with a guided warm-up of about four minutes. It starts with jumping jacks, the treadmill or the stairmaster, whichever you pick. Six drills with body weight, a pull-up bar and sometimes a light kettlebell, all in one open area, then light sets of the first lift.
- Workout data lives in Room. Android backup settings may apply. The internet permission is only for the YouTube player, which loads when you tap **Video**. Reference links open in a browser. Export from Settings to share your log as CSV.

## Build

Use Android Studio, a JDK 21 Gradle runtime and Android SDK 36. Minimum device version is Android 13. Set ANDROID_HOME or a local SDK path in local.properties. On Windows run the following in PowerShell.

    .\gradlew.bat testDebugUnitTest assembleDebug
    .\gradlew.bat assembleRelease

The debug variant uses a separate .preview application ID. The release variant preserves the original application ID and version 1 database schema for existing installations. It uses the local debug certificate for personal sideloading. Configure a dedicated release signing key for distribution. Android updates require the original certificate. Uninstalling erases the app data.

## Contribute

Friends and strangers welcome. [CONTRIBUTING.md](CONTRIBUTING.md) shows where things are and how to send a change. Every pull request is built and tested automatically.

## Evidence and limits

The rotation, exercise selection, example loads and ramp-up timing are adjustable programming choices. They have not been tested together as a clinical protocol.

- [ACSM overview of resistance training reviews](https://pubmed.ncbi.nlm.nih.gov/41843416/)
- [Warm-up load and subsequent training performance](https://pubmed.ncbi.nlm.nih.gov/39593476/)
- [Lat pulldown grip width](https://pubmed.ncbi.nlm.nih.gov/24662157/) and [limits of surface EMG for predicting growth](https://pubmed.ncbi.nlm.nih.gov/35006527/)

## License and credits

The code is under the [MIT license](LICENSE). Bundled material keeps its own license, listed here. The anatomy model is CC BY-SA 4.0, so changed versions of it must stay under that license.

- Exercise library from [free-exercise-db](https://github.com/yuhonas/free-exercise-db). The upstream photos are excluded.
- Movement clips made from the start and finish images of [Open Exercise Illustrations](https://github.com/hitmanrepo/open-exercise-illustrations), CC0, with `tools/make-loops.py`. The frames in between are computed with [RIFE](https://github.com/nihui/rife-ncnn-vulkan). Moves with large arm or leg swings switch between the original images instead. Every programmed lift and variation has one. Library exercises without their own images show a close relative (`similar.txt`), and the guide says so. The clips starting with `3d-` are rendered in Blender with the CC0 [Human Base Meshes](https://www.blender.org/download/demo-files/) by Blender Studio. The scripts are in `tools/clips3d`.
- [Écorché](https://github.com/Charleeh/ecorche) by Charleeh, based on BodyParts3D © The Database Center for Life Science and Z-Anatomy by Gauthier Kervyn. Mesh adaptation, rendered anatomy bust and model views are [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). See [full attribution and changes](app/src/main/assets/anatomy.md).
- DM Sans is bundled under the [SIL Open Font License](app/src/main/assets/DM-OFL.txt).
