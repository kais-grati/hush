# Hush

Hush is a local-first focus timer for Android. It only runs while the phone is
face-down, uses a short grace period for pickups, and tracks sessions, XP,
levels, streaks, achievements and quests.

## Features

- Face-down focus timer with 15/25/45/60-minute and custom blocks
- Grace period, strikes, emergency tokens and strict mode
- 24 soundscapes with offline library support and Freesound sync
- Focus history, scores, weekly stats, XP, levels and achievements
- Daily quests, presets and local profiles
- Shareable weekly/session cards and sound previews
- Optional Spotify playlist source after reaching level 12
- Foreground session service, notifications and process-death recovery

## Build

Requirements: JDK 17, Android SDK 35, and a `local.properties` file with:

```properties
sdk.dir=/path/to/android-sdk
SPOTIFY_CLIENT_ID=your_spotify_client_id
FREESOUND_API_KEY=your_freesound_api_key
```

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew testDebugUnitTest
```

The debug and release variants use the Android debug signing key by default.
Replace it with a production keystore before publishing.

## Data

- Room database: `hush.db` (schema version 1)
- Preferences: DataStore files `hush_settings` and `spotify`
- Package: `com.hush.focus`

## Spotify

Spotify playback requires the Spotify app and a Premium account. Without a
client id or Premium account the rest of the app remains usable.
