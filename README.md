# Hush

Hush is a focus timer that only runs when your phone is face-down. Pick a soundscape, set a block, and turn the phone over. Lift it and a short grace period gives you a chance to put it back before a strike. Finished blocks earn XP, build streaks, and unlock more soundscapes.

Kotlin · XML Views · Room · Retrofit · ExoPlayer · JobScheduler
minSdk 26 · compileSdk / targetSdk 35 · portrait phones · dark theme

---

## Run it on this machine

The Android SDK (API 35 + emulator/API 36 image) and JDK 17 are in `~/tools`.

```bash
cd ~/Documents/Github/HushApp
source ./dev-env.sh      # JAVA_HOME, ANDROID_HOME, adb, emulator, gradle toolchain
./run.sh                 # boots the emulator if needed, builds, installs, opens Hush
```

`run.sh` opens the `Hush_API_36` emulator window on the desktop. The emulator can be controlled from the terminal (or from Android Studio if you install it):

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.hush.focus/.app.MainActivity
adb exec-out screencap -p > /tmp/hush.png
```

### Freesound key (optional)

The app is fully usable without a key: it ships 24 curated, offline soundscapes in `assets/seed_sounds.json` with local waveforms and audio. The bundled previews are 90-second seamless loops, so a long session never has an audible restart. To sync the live library:

1. Create a Freesound account and an API key at <https://freesound.org/apiv2/apply/>.
2. Put it in `local.properties` (never committed):

```properties
FREESOUND_API_KEY=your_key_here
```

3. Rebuild. `BuildConfig.FREESOUND_API_KEY` is injected at build time. Pull to refresh in Sounds, or let `SyncJobService` update every 6 hours.

The sync makes at most 12 search requests (one per category), requests only the fields it needs, and merges by sound id while preserving local favourites and play counts.

### Spotify (level 12 unlock)

At level 12, Profile unlocks **Spotify**: Hush can start one of your playlists when a session begins and pause it when the phone is lifted. Hush never streams Spotify audio; the Spotify app stays the player, and Hush sends play/pause commands through the Web API. A Spotify Premium account, the Spotify app and an internet connection are required.

Setup:

1. In the Spotify developer dashboard, add the redirect URI `http://127.0.0.1:17890/callback`. The native Android package/SHA-1 fields are only needed if you switch to Spotify's App Remote SDK; the Web API flow does not use them.
2. Put the client ID in `local.properties` (never committed):

```properties
SPOTIFY_CLIENT_ID=your_client_id
```

3. Rebuild, open Profile → Spotify, connect in the browser, pick a playlist and turn on **Use Spotify in sessions**.

Only the client ID is used. The app never stores a client secret; the authorization uses PKCE with a loopback callback. Spotify development-mode apps are limited to five users until Spotify grants extended access.

---

## Rubric mapping

### Mandatory (5 points)

| Requirement | Where it lives | What to show |
|---|---|---|
| Background task talking to a remote API | `data/sync/SyncJobService.kt`, `data/remote/FreesoundService.kt`, `data/repo/SoundRepository.kt` | Pull to refresh in **Sounds**, then `adb shell dumpsys jobscheduler \| grep hush`; the job runs on a background coroutine and updates Room. |
| Custom list with downloaded multimedia | `ui/sounds/SoundsFragment.kt`, `ui/sounds/SoundsAdapter.kt`, `res/layout/item_sound.xml` | The Sounds list is a `RecyclerView` + `ListAdapter`/`DiffUtil` with server waveform images (`images.waveform_l`), duration, tags, author metadata, and a single-preview player. |
| Secondary screen with extended detail | `ui/detail/SoundDetailFragment.kt`, `res/layout/fragment_sound_detail.xml` | Tap a sound: large waveform (shared-element transition), description, author, licence, preview player, favourite, sessions with that sound. |
| Notifications | `session/HushNotifications.kt`, `session/FocusSessionService.kt`, channels created in `HushApplication` | Five channels: ongoing session, pickup alerts, session done, progress, library sync. Alerts appear when the phone is lifted or a strike is applied. |
| Share text | `share/ShareText.kt` | **History → share icon** or **Profile → Share my week** opens `ACTION_SEND` text/plain. Sound detail shares the sound link. |

### Optional (all implemented)

| Feature | Points | Where |
|---|---|---|
| Extra sensor (accelerometer + proximity) | 2 | `domain/FaceDownDetector.kt`, `session/FocusSessionService.kt` |
| Offline navigation with SQLite | 2 | Room is the source of truth (`data/local/HushDatabase.kt`); images/audio are cached; all tabs work in airplane mode. |
| Automatic updates via JobService | 2 | Periodic `SyncJobService` (6 h) and `DailyMaintenanceJobService` (3 h). Both use `JobScheduler` with persistence. |
| Edit and insert data | 1 | Preset create/edit/delete (`ui/profile/PresetEditDialog.kt`), custom duration from the Timer, editable session notes (`ui/summary`, `ui/history`). |
| Fragments | 1 | Every screen is a fragment in a single `MainActivity`, wired with Navigation Component and a bottom bar. |
| Login with “keep me signed in” | 1 | `ui/login/LoginActivity.kt`, `data/repo/AuthRepository.kt`; PBKDF2WithHmacSHA256 + random salt, local-only profiles. |
| Share multimedia | 1 | 1080×1350 PNG cards rendered with Canvas in `share/ShareCardRenderer.kt`, and cached preview audio in `share/ShareAudio.kt`; both exposed through `FileProvider`. |
| Additional | — | Spring motion, continuous-corner (“squircle”) components, custom timer ring, custom charts, haptics, Spanish strings, monochrome adaptive icon, TalkBack labels. |

The optional cap is 5 points; every optional item in the brief is implemented.

---

## Visual language

The second design pass replaces the Material defaults with a quieter, more physical system:

- **Near-black canvas** (`#08080A`) with graphite surfaces (`#121214` / `#1B1B1E`) and 12% white hairlines instead of outlined cards.
- **A single champagne accent** (`#E7C7A1`) used only for primary actions, active states and progress; coral is reserved for strikes and destructive actions.
- **Inter with tight tracking**, a large light timer display and a compact 10–13 sp supporting scale. The timer digits are fitted once to the widest possible value, so changing the preset never changes their size.
- **A 4.5 dp timer ring** with a barely-there radial glow, rendered on a single `Canvas`; the 96/104 sp digits live in a separate `TextView`.
- **A floating custom tab bar** (`HushTabBar`), iOS-style `HushSwitch` and `HushCheckbox`, true circular transport controls (`HushCircleFrame`) and a thin `HushProgressBar`.
- **Custom action sheets** (`HushSheets`) for every confirmation, choice and input; no Material alert dialogs remain.
- **Monochrome waveform artwork** in lists, with the accent shown only for the currently playing preview; white segmented filter pills.
- **Apple Music / Fitness hierarchy**: muted uppercase section labels, large numbers, grouped settings lists, circular achievement medallions and restrained dividers.

The design decisions are applied consistently across onboarding, login, timer, sounds, sound detail, summary, history and profile. Screenshots are in `docs/screenshots/`.

## Architecture

```
app/                 Application, AppContainer (manual DI), MainActivity, navigation
data/
  local/             Room entities, DAOs, database, DataStore preferences
  remote/            Freesound Retrofit service, DTOs, mappers
  repo/              Sound, Session, Player, Preset, Auth repositories; network monitor
  sync/              SyncJobService, DailyMaintenanceJobService, SyncState, scheduling
domain/              Pure Kotlin: FaceDownDetector, SessionEngine, scoring, XP,
                     levels, streaks, achievements, quests
session/             Foreground service, audio, notifications, haptics, SessionStore
ui/design/           Theme components: FocusRingView, squircle views, HushTabBar,
                     HushSwitch, HushCheckbox, HushCircleFrame, HushProgressBar,
                     HushSheets, springs, WeeklyBarsView, HourHeatmapView, preview player
ui/timer/            Timer screen, sound picker
ui/sounds/           Custom list + adapter
ui/detail/           Extended sound screen
ui/summary/          Post-session summary
ui/history/          Charts, records, session detail sheet
ui/profile/          Level, achievements, quests, presets, settings
ui/onboarding/       Three-page first-run flow with live flip demo
ui/login/            Local profile screen
share/               Text sharing and share-card rendering
```

### Data flow

- UI observes Room and `SessionStore` only.
- `FocusSessionService` owns the sensor listeners, `SessionEngine`, ExoPlayer and the wake lock.
- A session writes a small snapshot to DataStore. If the process dies, the next launch marks that session as aborted.
- `SessionRepository.finish()` performs the score/XP/streak/achievement/quest transaction in one Room transaction.
- Network sync upserts by id and preserves local fields.

### Session model

- Accelerometer low-pass filter α = 0.8, enter face-down after 1 s (600 ms with proximity near), exit after 300 ms above the hysteresis threshold.
- Grace period 5–20 s (default 10 s). A grace return is free; a grace expiry applies a strike.
- Gentle penalty: 30 s × strike. Strict: 30 s × 2^(strike−1), capped at 300 s.
- Score = clamp(100 × faceDown / (faceDown + away) − 10 × strikes, 0..100).
- XP = floor(faceDown minutes × 10 × combo), combo = 1 + 0.1 × min(clean streak, 10).
- Level thresholds: floor(100 × n^1.5); level 2 at 282 XP, level 5 at 1,118, level 10 at 3,162.
- Streaks qualify with a completed session scoring ≥ 50. One missed day can be covered by a freeze (max 2); a freeze is earned every 7 streak days.
- Two emergency tokens per local day cancel a pending strike; token time is excluded from away time.
- Calls (`MODE_RINGTONE`, `MODE_IN_CALL`, `MODE_IN_COMMUNICATION`) freeze the grace deadline and pause/resume audio; they never produce a strike.

---

## Build and test

```bash
source ./dev-env.sh
./gradlew assembleDebug          # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # 63 unit tests
./gradlew connectedDebugAndroidTest  # 4 Room DAO tests (emulator/device)
```

The debug APK is already built at `app/build/outputs/apk/debug/app-debug.apk`. `run.sh` builds, installs and opens it in the emulator window.

**63 unit tests** cover face-down streams, penalties, score, XP/levels, streaks, achievements, quests, the session state machine, and the sync merge rule. **4 Room DAO instrumentation tests** run on the emulator. Lint reports 0 errors. Results are in `docs/unit-test-results.txt` and `docs/androidTest-results.xml`.

Room schema export: `app/schemas/com.hush.focus.data.local.HushDatabase/1.json` (also copied to `docs/room-schema.json`). Instrumentation results: `docs/androidTest-results.xml`.

---

## Demo script (about 3 minutes)

1. **First run** — onboarding pages; the third page reacts when the emulator/phone is flipped. Tap **Start focusing**. Show the local login, tick **Keep me signed in**, create a profile.
2. **Timer** — choose 15/25/45/60 or a custom preset; open the sound picker; show strict mode; Start.
3. **Flip** — place the phone face-down (`adb emu sensor set acceleration 0:0:-9.81` on the emulator). Timer starts, audio loops.
4. **Grace** — lift it (`0:0:9.81`). The ring turns coral and gives a 10 s countdown. Put it back for a free return. Lift again, wait, show **Strike 1 · +30 s** and the high-priority notification.
5. **Token** — lift again and tap **Use a token**; no strike is added.
6. **Finish** — use a 1-minute custom preset for the demo, let it complete; show the summary, score ring, XP, strike timeline, note update, and **Share card** (PNG via FileProvider).
7. **Required list** — open **Sounds**. Point out custom adapter, waveforms, tags, durations, single-preview playback, locked levels, pull-to-refresh (JobService), offline pill and "Last updated".
8. **Detail** — open a sound: shared-element waveform, mini player, author/licence links, favourite, sessions with that sound. Tap **Share** and pick text or the cached preview audio.
9. **History** — weekly bars, pickup heatmap, records, sessions; open a session sheet, edit its note, delete it. Share the week (text).
10. **Profile** — level ring, achievements, claim a quest, create/edit/delete a preset, change grace/haptics, sign out and back in.
11. **Offline** — enable airplane mode, reopen Sounds/Detail/History/Profile; everything reads from Room and caches. Pull to refresh shows the quiet error while cached content remains.
12. **Jobs** — `adb shell dumpsys jobscheduler | grep -i hush` shows the periodic sync and daily maintenance jobs.

---

## Screenshots

| | |
|---|---|
| ![Timer, running](docs/screenshots/04-timer-running.png) | ![Grace period](docs/screenshots/05-grace.png) |
| ![Soundscapes](docs/screenshots/07-sounds.png) | ![Sound detail](docs/screenshots/08-sound-detail.png) |
| ![Summary](docs/screenshots/09-summary.png) | ![Share card](docs/screenshots/12-share-card.png) |

More: `docs/screenshots/` (onboarding, login, idle timer, sound picker, grace sheet, sign-out sheet, custom-length sheet, preset editor, offline mode, text sharing, session sheet, history, profile).

## Assets and licences

- Freesound API: <https://freesound.org/docs/api/>. Sounds and waveform images remain under their respective Creative Commons licences, shown on the detail screen with a link to the sound page.
- Seed soundscapes and waveforms were generated for this project and are CC0.
- Inter typeface, SIL Open Font License 1.1 — `app/src/main/assets/fonts/OFL.txt`.
- Icon set: custom outline vectors in the same 24 dp / 1.75 dp style.

## Known limitations

- Login is a local profile, not a server account. Data is not partitioned between profiles (the README states this explicitly, per the brief).
- Sensor behaviour varies by device; the foreground service is required so accelerometer events keep arriving with the screen off (verified on device, not guaranteed on every OEM).
- The emulator has synthetic sensors; real-phone behaviour for hysteresis and proximity is the reference.
- Live Freesound sync needs an API key; without it the app uses the bundled library. The seed preview audio is short and looped for the demo.
- Emulator audio uses the host PulseAudio server; if the host has no working audio route, previews are silent on the emulator but still play on a real device.
