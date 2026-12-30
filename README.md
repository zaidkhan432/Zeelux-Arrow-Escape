# ZeeLux Arrow Escape

**Professional 2D arrow escape puzzle game featuring 500 challenging levels, winding arrow animations, and advanced touch controls.**

Built natively for Android with **Kotlin** and **Jetpack Compose** (`applicationId`: `com.zeelux.arrowescape`), ZeeLux Arrow Escape challenges players to clear dense, interlocking winding-arrow boards by tapping arrows in the exact right release order—100% offline, with no accounts, ads, or internet connection required.

---

## Core Gameplay Mechanics
- **Connected Winding Arrows**: Every arrow has a clearly visible arrowhead, continuous connected orthogonal body, rounded 90° horizontal/vertical turns, and a defined escape direction.
- **Snake-Like Arrow Animations**: When a clear arrow is tapped, its arrowhead leads in its escape direction and the **entire body snakes along its exact original winding path** around every corner until exiting the board.
- **Optional Fading Dotted Trail**: Escaped arrows can leave a subtle fading dotted trail along their previous cells (toggleable in Settings).
- **Ray-Cast Blocking & Collision Detection**: An arrow can only escape if its full path ahead of the head is free of every other arrow's body, tail, and head.
- **Three-Heart Life System**: Start each level with 3 hearts. Clearing arrows costs no lives; tapping a blocked arrow highlights it in vivid **red**, plays incorrect-move/heart-lost cues, shows a clue explaining the blockage, and deducts 1 heart. Losing all 3 hearts triggers **LEVEL FAILED** (`Retry Level` / `Return to Menu`).
- **Hint & Clue System**: Persistent hint balance (`5` starting hints, `+1` per completed level, bonus hints on Daily Challenge and milestones). Hints highlight a **guaranteed valid clear arrow** with a dashed directional exit guide ray.

---

## 500-Level Progression Plan
Every level is deterministically generated with zero-allocation DAG acyclicity checks and independently verified solvable via forward peeling (`SnakePhysics.validateLevel`).

- **Arrow Count Progression**:
  - Level 1: `20–50` arrows
  - Level 2: `40–70` arrows
  - Level 3: `60–100` arrows
  - Level 4: `100–150` arrows
  - Level 5: `150–220` arrows
  - Level 6: `200–300` arrows
  - Levels 7–500: `200–300` arrows with escalating turns, tighter shapes, and deeper dependency chains
- **13 Difficulty Grades**: `Challenging Intro` (1–10), `Intermediate` (11–25), `Hard` (26–50), `Very Hard` (51–75), `Advanced` (76–100), `Expert` (101–150), `Master` (151–200), `Extreme` (201–250), `Insane` (251–300), `Legendary` (301–350), `Nightmare` (351–400), `Impossible Challenge` (401–450), `Ultimate Master Challenge` (451–500).
- **18 Board Silhouettes** & **10 Arrow Archetypes** (`Very Short`, `Short`, `Medium`, `Long`, `Extra Long`, `Snake`, `U-Shape`, `S-Shape`, `Zigzag`, `Spiral`).
- **Offline Daily Challenge**: Fresh deterministic 200–280 arrow puzzle seeded from the local calendar date (`+120` coins & `+2` hints on first daily clear).

---

## Pinch-to-Zoom & Touch Controls
- **Pinch OUT / IN**: Multi-touch zoom (`1.0×`–`5.0×`) centered smoothly around the midpoint between fingers.
- **Drag Pan**: Smooth horizontal and vertical panning within safe board bounds.
- **On-Screen Controls**: Dedicated `Zoom Out (−)`, `Zoom In (+)`, `Fit Board`, `Hint`, and `Restart` controls (`48.dp+` touch targets).
- **Smart Gesture Handling**: Distinguishes taps from drags and multi-touch gestures to prevent accidental arrow releases and double taps.

---

## Fixed Background Customization & Themes
- Default installation background is **Classic White** (`#FFFFFF`).
- Inside **Settings → Themes & Background**, customize with:
  - **Classic White**, **Light Grey**, **Ocean Blue**, **Soft Purple**, **Midnight Navy**, **Black** (unlockable via coins or cleared-level milestones).
  - **Gallery Image**: Uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- **Fixed to Screen**: Only the puzzle board and arrows zoom/pan; the background stays fixed in place. Dark themes and dark gallery photos automatically switch arrow lines to crisp white for contrast.

---

## Screens & Offline Audio
- **10 Screens**: Splash, Main Menu, Level Selection (20 range chips for levels 1–500), Gameplay, Pause Menu, Level Completed, Level Failed, Settings, Achievements (8 milestones at `10`, `25`, `50`, `100`, `200`, `300`, `400`, `500` levels), and Statistics.
- **Synthesized Offline Audio (`AudioEngine`)**: Looping Main Menu, Gameplay, and Victory BGM with smooth crossfading; SFX for arrow select, snake movement swoosh, escape, blocked arrow, heart lost, hint, button click, level complete, level failed, and praise tiers (`GOOD JOB!` through `MASTER SOLVER!`). Independent Music/SFX toggles, volume sliders, and haptic toggle.

---

## Technology & Android Compatibility
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (bundled fonts: `Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`)
- **Architecture**: MVVM (`StateFlow` + `ViewModel` + Coroutines) with engine modules separated from UI
- **Persistence**: Offline `SharedPreferences` JSON with automatic migration from `progress_v1` to `progress_v2`
- **Android SDK**: `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`, portrait orientation
- **Permissions**: Only `android.permission.VIBRATE` (zero storage/network permissions required)

---

## Project Structure
```text
app/src/main/java/com/example/
├── MainActivity.kt
└── arrowescape/
    ├── audio/        # AudioEngine.kt, HapticsHelper.kt
    ├── data/         # ProgressStorage.kt (offline JSON + v1->v2 migration)
    ├── engine/       # SnakeModels.kt, SnakePhysics.kt, SnakeGenerator.kt, LevelCatalog.kt
    ├── ui/
    │   ├── components/ # WindingArrowCanvas.kt, EscapeGraphics.kt
    │   ├── screens/    # Splash, MainMenu, LevelSelect, Gameplay, Settings, Achievements, Statistics
    │   └── theme/      # EscapeTheme.kt
    └── viewmodel/    # EscapeViewModel.kt
app/src/main/res/
├── drawable/         # zeelux_icon_v2_1798266776296.jpg & launcher vectors
├── font/             # space_grotesk.ttf, plus_jakarta_sans.ttf, jetbrains_mono.ttf
└── mipmap-*/         # Android adaptive launcher icons
app/src/test/java/com/example/
├── ArrowEscapeEngineTest.kt      # Validates all 500 levels, physics, hints, Daily Challenge
└── ArrowEscapePersistenceTest.kt # Robolectric persistence & migration tests
```

---

## Installation, Running & Building the APK
### Prerequisites
- Android Studio (latest stable supporting AGP & Kotlin Compose)
- JDK 11+ (or bundled Android Studio JBR)
- Android SDK (`minSdk 24`, `compileSdk 37`)

### Build & Run
1. Clone this repository:
   ```bash
   git clone https://github.com/<your-username>/ZeeLux-Arrow-Escape.git
   cd ZeeLux-Arrow-Escape
   ```
2. Open the folder in Android Studio and let Gradle sync (no API keys required; `.env.example` keeps unused placeholders commented out).
3. Run the unit & Robolectric test suite (validates all 500 levels):
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Build the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
5. Build a release APK (requires your own upload keystore configured via `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables — never commit keystores to Git):
   ```bash
   ./gradlew :app:assembleRelease
   ```

---

## Downloading the APK from GitHub
Every push to the `main` branch automatically triggers the **Build Android Debug APK** workflow (`.github/workflows/android-apk.yml`). It runs the unit/Robolectric tests, compiles an installable debug-signed APK named **`ZeeLux-Arrow-Escape.apk`**, verifies the APK integrity and bundled assets, saves it as a workflow artifact, and publishes a new **GitHub Release**.

### GitHub Actions Method
1. Open the repository on GitHub.
2. Select the **Actions** tab.
3. Open the latest successful **Build Android Debug APK** workflow run.
4. Scroll to **Artifacts** and download **`ZeeLux-Arrow-Escape-APK`**.
5. Unzip the downloaded archive to extract **`ZeeLux-Arrow-Escape.apk`**, then copy it to your Android device and tap to install.

### GitHub Releases Method (Direct Download)
1. Open the repository on GitHub.
2. Select **Releases** on the right-hand sidebar.
3. Open the latest release (`ZeeLux Arrow Escape v1.0.x`).
4. Under **Assets**, tap **`ZeeLux-Arrow-Escape.apk`** to download the APK directly.
5. Open the file on your Android device (allow "Install unknown apps" for your browser/file manager if prompted) to install.

> **Note:** Automated GitHub builds produce a **debug-signed APK** (`com.zeelux.arrowescape`) for testing and direct installation. Compiled APKs and keystores remain excluded from Git via `.gitignore` and are delivered only through GitHub Actions artifacts and GitHub Releases.

---

## Future Git Update Workflow
```bash
# 1. Check modified and untracked files
git status

# 2. Stage updated files
git add .

# 3. Commit your changes
git commit -m "Describe your update"

# 4. Push updates to GitHub
git push origin main

# 5. Pull the latest version on another machine
git pull origin main
```

---

## Current Development Status
- **Complete & Unit/Robolectric Verified**: All 500 levels generated and verified unique, deterministic, and solvable via `./gradlew :app:testDebugUnitTest` (11/11 tests passing), debug APK builds cleanly.
- **Note on Assets & Signing**: Currently uses the existing `zeelux_icon_v2_1798266776296.jpg` official logo asset; swap in a newer logo image anytime if desired. Keystores (`debug.keystore`, `debug.keystore.base64`, `*.jks`) and compiled APKs (`release/*.apk`) are excluded from Git via `.gitignore` for security.
- **Pending Verification**: Live visual/touch QA on a physical Android device or emulator (unavailable in the cloud build container) and signing a Play Store release APK/AAB with your private upload keystore.
