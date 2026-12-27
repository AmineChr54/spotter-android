# Contributing

Ideas, bug reports and code are welcome.

**An idea or a bug:** open an [issue](https://github.com/AmineChr54/spotter-android/issues). For a bug, say what you tapped, what happened and which phone you have.

**Code:**

1. Fork the repo and make a branch.
2. Open the folder in Android Studio. You need JDK 21 and Android SDK 36, nothing else: no accounts, keys or server.
3. Run the tests: `./gradlew testDebugUnitTest` (Windows: `.\gradlew.bat testDebugUnitTest`).
4. Try it on a phone or emulator. The debug build installs next to the real app and has its own data.
5. Open a pull request. A screenshot helps when something looks different.

## Where things are

Everything is in `app/src/main/java/com/amine/anvil`.

| Folder | What it does |
| --- | --- |
| `domain` | The training logic, without Android code. `Program.kt` is the plan, `Coach.kt` picks the weights, `Variants.kt` the versions of each exercise, `Why.kt` the reasons |
| `data` | Database and settings |
| `ui` | The screens |
| `src/test` | Tests for the training logic |

## House rules

- Keep it simple. Little text, one tap away.
- Training advice needs a source, best a study. Say so when it is only an opinion.
- Your training log stays on the phone. No tracking, no accounts.
- Never lose a saved workout. A database change needs a migration.
- Leave personal data out of code, screenshots and issues.
