# Olympus Odyssey

**Olympus Odyssey** (`com.liquid922.olympusodyssey`) is a turn-based Greek mythology card battler built natively for **Android** with Kotlin and Jetpack Compose, alongside a zero-build **iPhone & Mobile Progressive Web App (PWA)** in `docs/` ([Play on iPhone / Web](https://thomasccp.github.io/Olympus-Odyssey/)). Players summon Olympian gods, demigod heroes, and primeval monsters from a 34-card shuffled deck (17 unique mythic figures × 2 copies), trading tactical strikes, passive wards, and divine special powers until one side's pantheon stands victorious.

---

## Features

- **Two Battle Modes**
  - **Play vs AI (*Solo Odyssey*):** Three AI tiers (**Easy — Mortal**, **Normal — Hero**, **Hard — Olympian**) powered by heuristic threat/counter evaluation (e.g., minimizing reflected self-damage against *Anicetus*, saving *Hephaestus*'s freeze when an attack is already lethal, and reviving the highest-value fallen champion with *Hades*).
  - **Play vs Human (*2-Player Duel*):** Local pass-and-play with hand-privacy shielding (`Reveal Hand`) so players never accidentally see each other's cards during selection.
- **Interactive Card Inspection & Deployment**
  - **Hand Preview (`Confirm` / `Back`):** Tapping any card in your hand opens an enlarged preview displaying full artwork, Greek epithet, HP, attacks, and abilities before confirming deployment.
  - **Arena Inspection:** Tapping any active card in the arena enlarges it (including frozen status) and returns cleanly on tap or system Back.
- **Player-Controlled Wheel of Fate (*Koalemos*)**
  - Tapping **Spin (1–10×)** launches a continuous `780°/sec` wheel spin with per-slice pitch-rising ticks and haptics.
  - The wheel keeps spinning until the player taps **STOP!**, applying smooth velocity-continuous momentum braking (`~1.25` turns + `2–3` slices) before locking in `10–100` damage.
- **Pantheon Museum**
  - Browse all 17 unique cards in an adaptive gallery and read each figure's mythic epithet, combat stats, abilities, and Greek mythology backstory with `◀ Prev` / `Next ▶` navigation.
- **Procedural Greek Lyre Music, Combat SFX & Haptics**
  - 100% original, royalty-free 16-bit PCM audio synthesized on-device (D-Dorian *Temple* lyre loop for menus/museum, E-Phrygian/Dorian *Battle* loop during matches, plus 10 combat/UI SFX).
  - Persistent **Music**, **Sound Effects**, and **Vibrations** toggles in **Settings** (all enabled by default).
- **Greek Obsidian & Antique Gold UI (Portrait & Landscape)**
  - Full-bleed key art title screens, phase-aware animated combat herald (`ArenaTopHud`), custom `Canvas` vector emblems, animated vitality bars, 3-tab **Olympus Battle Codex** (*How to Play*), and adaptive portrait/landscape layouts.
- **In-App Feedback & Google Play Reviews**
  - **Messenger of Hermes (`FeedbackDialog`):** 5-star rating, topic chips, optional device diagnostics, direct Google Play Store listing link, email compose (`mailto:`), and clipboard fallback, plus an automatic 14-day-throttled Google Play In-App Review prompt (`com.google.android.play:review`) after match victories.
- **iPhone & Mobile Progressive Web App (`docs/`)**
  - Full feature parity on iOS Safari and iPhone Home Screen standalone mode (`Add to Home Screen`), including all 17 WebP cards, Easy/Normal/Hard AI, 2-Player pass-and-play shielding, Canvas *Wheel of Fate*, Pantheon Museum, 3-tab Battle Codex, Web Audio Greek lyre & combat SFX synthesis, and offline Service Worker caching.

---

## Tech Stack

| Component | Version / Details |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` (AGP 9 built-in Kotlin), Java `17` target |
| **Android Gradle Plugin** | `9.5.3` |
| **Gradle Wrapper** | `9.9.3` (Toolchain JVM `21` via `gradle-daemon-jvm.properties`) |
| **SDK Levels** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 37.2` |
| **UI Toolkit** | Jetpack Compose BOM `2026.11.01`, Material 3, Edge-to-Edge |
| **Play Integration** | Google Play In-App Review `2.0.2` (`com.google.android.play:review`) |
| **Architecture** | MVVM + Unidirectional Data Flow (`ViewModel` + `StateFlow<GameUiState>`) |
| **Android Audio** | Procedural PCM `.wav` synthesis + `MediaPlayer` (looping music) & `SoundPool` (SFX) |
| **iPhone / Web PWA** | Vanilla ES6 JS, HTML5 Canvas, Web Audio API (`DynamicsCompressorNode`), Service Worker (`v2`) |
| **Release Optimization** | R8 full shrinking/optimization (`optimization { enable = true }`) + WebP drawables |

---

## Project Structure

```text
├── app/src/
│   ├── main/
│   │   ├── java/com/example/greek_card_deck/
│   │   │   ├── MainActivity.kt                  # Edge-to-edge host, lifecycle audio/prefs wiring, BackHandler routing
│   │   │   ├── audio/
│   │   │   │   └── GameAudioManager.kt          # Procedural Greek lyre & SFX WAV synthesizer, MediaPlayer + SoundPool
│   │   │   ├── model/
│   │   │   │   ├── GameModels.kt                # Immutable Card, Attack, AttackEffect, PassiveAbility, SpecialPower, GameState
│   │   │   │   └── Deck.kt                      # 17 unique mythic card templates (stats, abilities, lore) & 34-card dealer
│   │   │   ├── util/
│   │   │   │   └── PlayStoreReviewHelper.kt     # Google Play Store deep link & post-victory Play In-App Review helper
│   │   │   └── ui/
│   │   │       ├── GameViewModel.kt             # GameUiState, turn/match state machine, CombatEngine & AI heuristics
│   │   │       ├── components/
│   │   │       │   ├── MythicUiComponents.kt    # Shared Obsidian & Gold tokens, ArenaTopHud, CombatActionBanner, vector icons
│   │   │       │   └── CardComponents.kt        # PlayerArea, MultiHitSpinWheel, DamageBurst, Hand/Arena inspection overlays
│   │   │       ├── screens/
│   │   │       │   ├── MenuScreens.kt           # MainMenuScreen, DifficultySelectionScreen, GameOverScreen, Codex/Feedback dialogs
│   │   │       │   └── MuseumScreen.kt          # Pantheon Museum adaptive card grid & mythology lore reader
│   │   │       └── theme/
│   │   │           ├── Color.kt / Type.kt / Theme.kt
│   │   └── res/
│   │       └── drawable/                        # Optimized .webp card art, title_image.webp, and game_background.webp
│   └── test/
│       └── java/com/example/greek_card_deck/
│           └── ExampleUnitTest.kt               # JVM unit tests for Deck, CombatEngine, AI, Museum, Hand Preview & Spin Wheel
└── docs/                                        # iPhone & Mobile Progressive Web App (GitHub Pages root)
    ├── index.html                               # iOS standalone meta tags, viewport-fit=cover & Service Worker bootstrap
    ├── manifest.webmanifest                     # Standalone PWA manifest & icon declarations
    ├── sw.js                                    # Network-first code + cache-first artwork offline Service Worker (v2)
    ├── styles.css                               # Obsidian & Antique Gold responsive UI + iOS safe-area insets
    ├── audio.js                                 # iOS-hardened Web Audio Greek lyre & combat SFX synthesizer
    ├── cards.js                                 # 17 card templates, 34-card dealer, CombatEngine & Easy/Normal/Hard AI
    ├── app.js                                   # State machine, Canvas Wheel of Fate, Museum, Codex, Settings & Feedback
    └── assets/                                  # 21 .webp art files + apple-touch-icon.png (180x180), icon-192/512.png
```

---

## Pantheon Card Roster (17 Unique Figures)

Each match shuffles **2 copies** of every template below (**34 cards total**, **17 dealt per player**):

| Card | Epithet | Max HP | Attacks | Passive / Special Power |
| :--- | :--- | :---: | :--- | :--- |
| **Alexiores** | Immortal Warden of Citadels | 100 | Punch (70), Kick (80) | **Passive:** Armor `-20 DMG` taken |
| **Anicetus** | The Unconquerable Sentinel | 10 | Punch (5) | **Passive:** Reflects damage back to attacker |
| **Aphrodite** | Olympian Goddess of Love & Beauty | 80 | Love Distract (50), Attack (30) | — |
| **Apollo** | God of Light, Music & Prophecy | 80 | Charm (50), Bow (40) | — |
| **Ares** | Olympian God of War & Battle Fury | 80 | Punch (50), Full Out Attack (60) | — |
| **Artemis** | Goddess of the Hunt & Wilderness | 80 | Sword (60), Bow (50) | — |
| **Athena** | Goddess of Wisdom & Strategic Warfare | 90 | Wise Attack (60), Distracting Faint (40) | — |
| **Brontomelos** | Colossus of Rolling Thunder | 400 | Thunder Stomp (60), Rumble (40) | — |
| **Eros** | Winged God of Desire | 70 | Love Bind (60), Punch (40) | — |
| **Hades** | Sovereign of the Underworld | 90 | Dead Army (20), Curse (10) | **Special (1×):** Revive 1 fallen card from graveyard to hand |
| **Hephaestus** | God of Fire & Master Smith of Olympus | 75 | Trap (60), Flamethrower (40) | **Special (1×):** Freeze opponent's active card for 1 round |
| **Hercules** | Champion of the Twelve Labors | 200 | Punch (100), Kick (160), Rock (190), Headbutt (180) | — |
| **Hermes** | Winged Messenger of the Gods | 90 | Dizzying Speed (50), Punch (40) | — |
| **Koalemos** | Spirit of Folly & Reckless Fortune | 150 | Punch (`1–10×` × 10 = `10–100`) | **Interactive Wheel:** Spin & tap STOP to lock hit count |
| **Poseidon** | Earth-Shaker & Lord of the Seas | 95 | Flood (50), Trident (60), Waterball (10) | — |
| **Python** | Primeval Dragon of Delphi | 180 | Bite (150), Whack (100) | — |
| **Zeus** | King of Mount Olympus & God of Thunder | 100 | Big Bolt (70), Thunderbolt (50) | — |

---

## Developer Notes & Architectural Decisions

### 1. Procedural Audio Synthesis (`GameAudioManager.kt`)
- Rather than bundling megabytes of MP3/OGG files or risking third-party audio copyright claims, `GameAudioManager` synthesizes 16-bit mono PCM `.wav` files (`22,050 Hz`) on a background `ExecutorService` into `context.cacheDir/synth_audio_v1`.
- **Seamless Music Loops:** Plucked lyre harmonics use a *wrapped echo tail* (any reverb/delay extending past `totalSamples` wraps via `% totalSamples` into the start of the buffer), allowing `MediaPlayer.isLooping = true` to loop seamlessly without clicks.
- **Lifecycle Safety:** `MainActivity` observes `Lifecycle.Event.ON_RESUME` and `ON_PAUSE` via `DisposableEffect`, automatically pausing background music when the app leaves the foreground and releasing `MediaPlayer` / `SoundPool` on disposal.
- If you tweak synthesis waveforms or melodies in `GameAudioManager.kt`, bump the cache folder name (`synth_audio_v1` → `synth_audio_v2`) so existing installs regenerate cached `.wav` files.

### 2. Interactive Wheel of Fate Physics (`CardComponents.kt` & `GameViewModel.kt`)
- Slices `1..10` are rendered clockwise (`startDeg = -90f + index * sweepDeg + currentAngle`). As `wheelAngle` increases clockwise at `780°/sec` (`withFrameNanos`), slices pass beneath the 12-o'clock pointer in descending index order.
- When a human player taps **STOP**, `CombatEngine.resolveStoppedWheelHits` advances `2..3` slices along that exact rotation direction (`(currentIdx - coastSlices)` mod `sliceCount`), and `MultiHitSpinWheel` animates forward by `360° + forwardToLanding` (`~432°–468°` over `820 ms`) using `CubicBezierEasing(0.30f, 0.42f, 0.15f, 1f)`—preserving `C1` angular velocity continuity from free-spin into braking with zero visual jump.

### 3. AGP 9 Optimization & Unit Testing
- `app/build.gradle.kts` uses AGP 9's `buildTypes.release.optimization { enable = true }` (replacing legacy `isMinifyEnabled = true` / `isShrinkResources = true`).
- Under AGP 9.5+, `:app:testReleaseUnitTest` is not created when release optimization is enabled. Always run JVM unit tests via **`:app:testDebugUnitTest`**.

### 4. WebP Drawables
- All card illustrations and backgrounds in `app/src/main/res/drawable/` use lossy WebP (`minSdk = 24` natively supports lossy + alpha WebP), reducing drawable footprint from `~9.67 MB` to `~1.08 MB` without changing `R.drawable.*` resource IDs. When adding new cards, convert artwork to `.webp` (quality `80–85`) before committing.

### 5. Release Signing & Google Play Publishing
- Signing credentials are **never** hardcoded or committed to Git. Configure them in untracked `local.properties` (or environment variables of the same name):
  ```properties
  OLYMPUS_ODYSSEY_KEYSTORE_FILE=C:\\path\\to\\your-upload-keystore.jks
  OLYMPUS_ODYSSEY_KEYSTORE_PASSWORD=your_keystore_password
  OLYMPUS_ODYSSEY_KEY_ALIAS=your_key_alias
  OLYMPUS_ODYSSEY_KEY_PASSWORD=your_key_password
  ```
- When all four properties are present, `:app:bundleRelease` automatically signs the release Android App Bundle (`.aab`).
- **R8 & Play Review Dependency:** Keep the base `com.google.android.play:review:2.0.2` artifact rather than `review-ktx:2.0.2` (`review-ktx` references compile-only `com.google.android.gms.common.annotation.NoNullnessRewrite`, which fails R8 full shrinking under AGP `9.5+`).
- Increment `versionCode` (monotonically increasing integer required by Google Play) and update `versionName` in `app/build.gradle.kts` before uploading a new release bundle to Play Console.

### 6. iPhone & Web Progressive Web App (`docs/`)
- A standalone, zero-build-step **iPhone & mobile Progressive Web App (PWA)** lives in `docs/` (`~1.55 MB` total, including all 17 `.webp` card illustrations, `apple-touch-icon.png`, offline Service Worker `sw.js`, Web Audio Greek lyre & SFX synthesizer `audio.js`, `cards.js`, and `app.js`).
- **iOS Safari Touch & Modal Event Delegation (`app.js`, `styles.css`):**
  - All interactive `[data-action]` controls are rendered as native `<button type="button">` elements with `touch-action: manipulation` so iOS WebKit dispatches tap `click` events reliably without 300 ms delay.
  - Modal cards must **not** call `event.stopPropagation()` inline (which blocks delegated clicks on buttons inside modals); instead, `resolveActionElement()` ignores `.modal-backdrop` clicks unless `event.target === el`.
  - `#app` uses `position: fixed; inset: 0` for consistent full-screen sizing across all iOS Safari versions, and form inputs use `font-size: 16px` to prevent Safari auto-zoom on focus.
- **iOS Web Audio, Silent-Switch & App-Switch Recovery (`audio.js`):**
  - iOS WebKit requires `touchend`, `pointerup`, or `click` (not `touchstart`/`pointerdown`) to activate `AudioContext`. `GameAudioEngine` unlocks on activating gestures, sets `navigator.audioSession.type = 'playback'` (toggling `'auto'` → `'playback'` after interruptions on iOS 17+) alongside a reusable 16-bit PCM silent WAV `<audio>` fallback (iOS 15/16) so audio plays even when the iPhone Ring/Silent switch is on Silent.
  - When returning after switching to other apps or lock-screen sleep (`visibilitychange`, `pagehide`/`pageshow`, `blur`/`focus`, `ctx.onstatechange === 'interrupted'`, or stalled `ctx.currentTime` watchdog), `GameAudioEngine` attempts a verified clock-advancing soft resume and cleanly destroys & rebuilds any wedged `AudioContext` on the first touch while preserving melody position (`stepIndex`).
- **iOS Taptic Engine Haptics (`audio.js`, `app.js`):**
  - Because iOS Safari does not implement `navigator.vibrate()`, `GameAudioEngine` creates a persistent offscreen `<input type="checkbox" switch>` and attaches transparent `<label for="ios-haptic-switch">` hit overlays on interactive buttons when running on iOS with Vibrations enabled (deferring `#app` re-renders via `queueMicrotask` so WebKit completes the native `UISwitch` Taptic Engine pulse on every trusted tap across iOS 18+ / 26.5+). Note that Apple blocks non-gesture background haptics on iOS web, so async AI-turn vibrations only occur on Android browsers supporting `navigator.vibrate()`.
- **Landscape Layout & RFC 6068 Feedback Email (`app.js`, `styles.css`):**
  - Card selection preview and active card inspection modals (`.card-inspect-modal`) switch from a vertical portrait stack to a side-by-side two-column CSS Grid in landscape (`@media (orientation: landscape) and (max-height: 640px)`), sizing `.modal-card` against `100dvh` so action buttons (`← Back`, `✓ Confirm Card`, `Back to Battle`) remain fully visible on screen in both portrait and landscape.
  - Feedback `mailto:` links encode line breaks as RFC 6068 CRLF (`\r\n` → `%0D%0A`) with non-empty blank-line spacing (`%0D%0A%20%0D%0A`) so iOS Safari, Apple Mail, and mobile mail composers preserve multi-line formatting.
- **iOS Full-Bleed Top Clearance & Viewport Alignment (`index.html`, `styles.css`, `app.js`):**
  - Keeps full-bleed artwork behind the status bar (`apple-mobile-web-app-status-bar-style="black-translucent"`, `#app` anchored with `top: 0; right: 0; bottom: 0; left: 0;` without an over-constraining `height: 100%` so no bottom gap occurs), while setting `--ui-top-pad` on iOS portrait (`max(38px, calc(var(--top-bar-reserve) + 26px))` with a `59px` / `22px` standalone fallback in `syncIosViewportMetrics()`) so top buttons and HUD sit comfortably below the status bar.
- **Desktop Mouse / Cursor Support (`app.js`, `styles.css`):**
  - On desktop pointers (`@media (hover: hover) and (pointer: fine)`), horizontal card strips (`.hand-strip` in hand selection and Hades's Underworld Revival) support vertical mouse-wheel-to-horizontal scrolling, grab-and-drag panning (`pointerType === 'mouse'` with accidental-click suppression), `‹` / `›` scroll arrow buttons, a thin gold scrollbar, and preserved `scrollLeft` across modal previews, while keeping mobile touch screens completely unchanged.
- **Cache Versioning (`sw.js`, `index.html`):**
  - `sw.js` (`olympus-odyssey-pwa-v14`) uses **network-first** caching (falling back to cache offline) for HTML/CSS/JS/manifest and **cache-first** for static `.webp`/`.png` artwork. Whenever files in `docs/` are updated, increment `?v=<N>` in `index.html` and `PRECACHE_URLS` / `CACHE_NAME` in `sw.js` so installed Home Screen apps refresh cleanly.
- **GitHub Pages Deployment:** In GitHub repository **Settings → Pages**, set **Source** to **Deploy from a branch** → branch `master` → folder `/docs`. Players on iPhone can open `https://thomasccp.github.io/Olympus-Odyssey/` in Safari and tap **Share → Add to Home Screen** for full-screen offline play.

---

## Build & Test Commands

> **Windows / Android Studio JBR Tip:** If `JAVA_HOME` is not set globally in your shell, point it to Android Studio's bundled JetBrains Runtime (`jbr`):
> ```powershell
> $env:JAVA_HOME = "C:\Program Files\Android\Android Studio1\jbr"
> ```

```powershell
# Run JVM unit tests
.\gradlew.bat :app:testDebugUnitTest

# Build debug APK (output: app/build/outputs/apk/debug/app-debug.apk)
.\gradlew.bat :app:assembleDebug

# Build signed R8-optimized release App Bundle for Google Play
# (output: app/build/outputs/bundle/release/app-release.aab)
.\gradlew.bat :app:bundleRelease
```
