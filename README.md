# Pawdoku

A logic puzzle for Android. Place one animal in every row, every column and every colored region, and make sure no two animals touch, not even diagonally.

## Features

- **Dog and cat themes.** Each theme has its own art, colors and wording: dogs need their own yard, cats their own rug.
- **Every puzzle has exactly one solution, and you can always reach it by logic alone.** Puzzles are generated on the device and checked by a solver.
- **Levels** that get harder as you go (5×5 up to 9×9).
- **Free play** at any size, on Easy, Medium or Hard.
- **A daily puzzle,** the same for everyone on a given day. It's 7×7 Medium on weekdays and 8×8 Hard at weekends, and it keeps a streak.
- **Hints** that show the next step you can work out, highlight the cells involved, and explain why.
- **3 lives, undo, and auto-✕:** after you place an animal, the cells it rules out are crossed off for you.
- **Stats:** solve counts, win rate, best and average times, and daily streaks.
- **Private and offline.** No ads, no trackers, and no internet permission.

## Install

Download the latest APK from [Releases](../../releases) and open it on your phone. You may need to allow installs from your browser or file manager.

Every release is signed with the same key, so newer versions install over older ones. The signing certificate's SHA-256 fingerprint is:

```
C2:74:E3:D1:4D:E8:A3:09:68:2D:A5:5E:AB:7C:39:55:9F:9B:F6:63:6F:74:A6:63:29:B5:95:4E:9D:E4:4B:3D
```

Requires Android 7.0 or newer.

## How to play

- **Tap** a cell, or **drag** across several, to mark them with ✕.
- **Double-tap** or **hold** a cell to place an animal. A wrong placement costs a ♥.
- Stuck? **Hint** shows the next logical step. **Show me** makes that move for you.

## Build

You need JDK 17 and the Android SDK.

```sh
./gradlew testDebugUnitTest   # run the unit tests
./gradlew assembleDebug       # build a debug APK: app/build/outputs/apk/debug/
```

Release builds are signed with a key that is not in this repository. To build your own signed release, create a `keystore.properties` file in the project root:

```properties
storeFile=/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Then run `./gradlew assembleRelease`. Without that file you get an unsigned release APK.

## How it works

- `game/Generator.kt`: picks a random valid placement, grows regions around it, then adjusts region borders until a backtracking solver (`game/Solver.kt`) finds exactly one solution.
- `game/Logic.kt`: a human-style solver. It applies techniques such as last spot, confined, lookahead and group counting. The same code powers the hints and rates each puzzle's difficulty by the hardest technique it needs.
- `game/Levels.kt`: generates puzzles from a fixed seed, so the same level or date always gives the same puzzle.

## License

Copyright (C) 2026 siesta5787

Pawdoku is free software: you can redistribute it and/or modify it under the terms of the [GNU General Public License v3.0](LICENSE), or (at your option) any later version.

It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the [LICENSE](LICENSE) file for details.
