# KanjiForge

An offline Android app for learning Japanese kanji, words and handwriting. The app is written in Kotlin with Jetpack Compose. It stores your progress on the device and requests no internet permission.

## Install

Download the latest APK from [GitHub Releases](https://github.com/Saurav220/Kanji-learning-app/releases/latest). Choose **arm64-v8a** for Android phones or **x86_64** for Windows Subsystem for Android on Intel or AMD PCs. Install over your existing copy to keep your progress.

## Daily recall

Start a round from **Daily recall** on Home. Each round covers up to five kanji.

1. Meet new characters through a memory story, stroke playback and an example word when available. Personal notes take precedence over generated stories.
2. Match the kanji to its meaning. Previously studied characters appear without a preview.
3. Draw the kanji from memory or picture it, reveal the answer, then compare and grade yourself. Miss a drawing and you get one more chance later in the round.

One completed pair of checks schedules one review. Getting both right earns **Good**. Tap **Hint** for a reading or a word with the target hidden. A correct answer with help earns **Hard**. A miss on either check earns **Again**. The summary shows first attempts, recoveries and the next review intervals. Replaying misses or choosing free practice leaves review dates unchanged.

The default daily allowance is five new kanji. Change it in Settings or use the gear beside the round title. Saved limits take precedence. A recent practice miss gets priority within the due queue or the available new slots. Other due cards are ordered by estimated recall. New characters otherwise follow the JLPT decks from N5 to N1, then the rest of the catalog.

On Home, **Your kanji** groups characters by learning stage. Tap one for its review history or choose **View all** to filter the Kanji Wall. **Learned** means the review interval has reached 21 days and the character has no active difficulty flag. Completed arcade sessions count toward study history without awarding session XP twice.

| Today | Meaning check |
| --- | --- |
| ![Daily recall on the Android home screen](docs/screenshots/home.png) | ![Choosing the meaning of 日](docs/screenshots/recall.png) |

## Explore and practice

- Browse 13 kanji sequences, saved sets, kana, radicals, graded sentences and the offline dictionary.
- Practice with flashcards, multiple-choice or typed quizzes, guided writing, and the three Arcade Dojo games.
- Track your streak, quests and memory stages. Customize motion, haptics, sounds and theme. Pronunciation uses an installed Japanese text-to-speech voice.
- Export or restore a JSON backup in Settings. Keep a copy before uninstalling or clearing app data.

## Build

Use JDK 17, Android SDK platform 37 and the Gradle wrapper. The minimum Android SDK is 24. The default build targets ARM64.

The app needs two local assets in `app/src/main/assets/reference/`

- `catalog.sqlite.gzbin`
- `manifest.json`

These catalog assets are ignored by Git. If you already have them, skip the data packaging step. Otherwise, place your authorized reference export in `data/reference/` and run the following command with Python 3.10 or newer.

~~~powershell
python scripts/package_android_reference.py
~~~

The packager expects manifest.json and the compressed catalog, words, names, sentences, Outlier and link tables. See [data provenance](docs/data_sources.md) for details. The independent open-data importer produces different files. A fresh checkout without the catalog can run the unit tests but cannot open the full study library.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
~~~

Allow about 450 MB of additional storage for first-launch verification and extraction. To also build for an x86_64 emulator, use the optional Gradle property below.

~~~powershell
.\gradlew.bat -PincludeEmulator :app:assembleDebug
adb -e install -r app/build/outputs/apk/debug/app-x86_64-debug.apk
~~~

## Source layout

| Path | Contents |
| --- | --- |
| app/src/main/kotlin/com/kanjiforge/app/domain | FSRS scheduler, recall planning, study models, mnemonic stories and quests |
| app/src/main/kotlin/com/kanjiforge/app/ui | Compose screens, navigation and drawing controls |
| app/src/main/kotlin/com/kanjiforge/app/data | Room, DataStore, backup and SQLite catalog loading |
| app/src/test/kotlin | Kotlin tests and in-memory adapters |
| scripts | Optional offline data preparation utilities |
| data/sources | Public dataset metadata and checksums |
| docs/licenses | Local copies of upstream terms and documentation |

## Licensing

The [MIT license](LICENSE) covers the source code. See [third-party notices](THIRD_PARTY_NOTICES.md) and [catalog provenance](docs/data_sources.md) before distributing data or a build containing local assets.
