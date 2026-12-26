# Gym notes

Feedback from training with the app, newest session first.

## 25 December 2026

Works well, keep: focus mode, the idea of the warm-up, logging reps plus reps left in the tank.

| Wish | What was built in 2.2 | Phone test |
| --- | --- | --- |
| Longer vibration, about 2 seconds | One continuous buzz at full strength. 2 seconds felt too long on the phone, now 1 second | done |
| Hear it in the headphones | Three rising beeps, headphones only, alarm volume | open |
| Pull me out of Instagram when the set is due | Beta switch in Settings, off by default. Spotter opens itself when rest ends, but never during a call or while the microphone is in use (talking to Claude). Needs "Display over other apps" once | open |
| Warm-up as part of the workout, like focus mode, detailed, by day, 4–5 minutes | Guided steps with timer: 3 min incline walk or stairmaster with arm moves, then 2 drills. Light sets of the first lift follow | open |
| Normal pull-ups, not assisted | Strict / Assisted switch behind Variation on the pull-up card, strict by default. In strict mode the coach never suggests assistance, even after a set to failure | open |
| Different versions of an exercise (machine, dumbbells, bar, pulldown grips) | Variation button on every planned lift. Each version has its own log and weights, the choice is kept. 100 kg on the leg press never turns into a free-weight number | open |
| Smarter weights: 18 kg × 12 with 4+ left suggested 18 kg again | The next set now goes up right away (here 20 kg × 8), and so does the next workout. About 15% per step at most | open |
| Did another version than the one logged | History, open a workout, tap Correct under a lift. Moves the sets to the right version, and switches pull-ups between strict and assisted | open |
| Body weight tracker that accounts for clothes, shoes, phone, backpack | Card on the Progress tab. Type the scale value, tap what you wear, see the estimate. Item weights can be corrected, last selection is remembered, 7-day average, chart, CSV | open |
| Minimalistic: main thing big, the rest hidden | Focus mode is the default. Extra exercise and manual timer sit behind More, Strict / Assisted behind Variation, credits behind one line in Settings | open |
| Shorter rest for biceps, long rest for compounds | Biceps and triceps isolation 90 → 75 seconds. Compounds stay at 2–3 minutes | open |
| Keep all the data | Already there: every set stores weight, reps, reps left, assisted and time. CSV export in Settings has all of it | done |

## Rest times: what the research says

| Lifts | Rest in the app |
| --- | --- |
| Bench press, Romanian deadlift | 3 min |
| Pull-up, shoulder press | 2:30 |
| Leg press, hack squat, incline press, row, pulldown | 2 min |
| Leg curl, calf raise | 1:30 |
| Biceps, triceps, lateral raise, reverse pec deck | 1:15 |

- Growth: a [2024 meta-analysis](https://pubmed.ncbi.nlm.nih.gov/39205815/) of 9 studies found a small benefit above 60 seconds and no clear extra benefit above 90. The estimates are uncertain.
- Compound vs isolation: in a [2016 study](https://read.qxmd.com/read/26907842/effect-of-different-interset-rest-intervals-on-performance-of-single-and-multijoint-exercises-with-near-maximal-loads) with near-maximal loads, 2 minutes was enough for the machine fly while the bench press needed 3–5. An [older one](https://pubmed.ncbi.nlm.nih.gov/21993029/) saw similar patterns for both types.
- Biceps: in a [small 2020 study](https://iopscience.iop.org/article/10.1088/1742-6596/1529/2/022025/meta) of 15 trained men, 90 and 120 seconds gave more curl reps than 60. For rows, 120 beat both 60 and 90.
- Strength: a [2016 trial](https://pubmed.ncbi.nlm.nih.gov/26605807/) of 21 trained men favored 3 minutes over 1. A 2026 review reportedly found no clear strength benefit from longer rest. Only a search summary of it was read.
- So short rest for biceps saves time at little cost. It is not better because the muscle stays under stress. 75 seconds is a judgement call between 60 and 90, no study tested it here.

Mostly abstracts and search summaries were read, not the full papers.

## Built in 2.3

| Idea | Where | Phone test |
| --- | --- | --- |
| Beat last time | "To beat" line on each set, green ▲ on a logged set that was better than last time | open |
| Voice in the headphones: "Set 3. 60 kilos, 6 reps." | After the chime, uses the phone's own English voice. Own switch in Settings. Quiet during calls and while the microphone is in use | open |
| Ten-second check-in | Before the warm-up: energy, then optionally last meal, last coffee, how full the gym is. Skip is always there. From 8 check-ins the Progress tab compares good and bad days | open |
| Forecast date for the 100 kg bench | Tap the bench tile. Needs 5 bench days over 3 weeks, and shows no date without a clear trend | open |
| Weekly streak | Line under the calendar. Three workouts make a week, the running week never breaks the streak | open |
| Muscle map of the week | Progress tab. Trained muscles light up, bars show the way to 10 sets. Helping muscles count half | open |
| "Set ready" bubble | Settings, "When rest ends in another app": alert only, bubble (default) or open Spotter (beta). Needs "Display over other apps" once | open |
| Best version per exercise | "Best pick" and "Good pick" marks behind Variation, from [exercise-research.md](exercise-research.md). The calf raise is now standing by default | open |
| New body | Muscle figure with a more athletic build and adjustable shape under Anatomy | open |

## Ideas, not built

- Sunday recap with total weight, best set and one goal.
- More machine types, for example a leg press with a weight stack next to the plate-loaded one.
- Charts for reps left and weekly volume.
- A last set to failure (0 left) currently makes the coach ease the weight next time, on every lift. Maybe ignore it when only the last set was to failure.

## To check on the phone

- [ ] Bubble chosen, rest ends while Instagram is open: bubble shows, a tap comes back, it leaves after 20 seconds
- [ ] Voice says the right set in the headphones, audible over music, nothing from the phone speaker
- [ ] "Open Spotter" chosen, rest ends while Instagram is open: buzz, chime, Spotter comes to the front
- [ ] Same during a call and while talking to Claude: buzz and bubble only, app stays
- [ ] Same with the screen locked: buzz and chime (Spotter waits behind the lock screen)
- [ ] Chime with music playing over Bluetooth: audible, and nothing from the phone speaker
- [ ] +30s, -30s and stop move or cancel the alarm
- [ ] Finishing the workout during rest: no alert afterwards
- [ ] Variation on the leg press and lat pulldown, before and after logging a set
- [ ] Weigh in with and without clothes, adjust one item
- [ ] Warm-up in focus mode, days A, B and C, both machines
