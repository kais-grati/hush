# Hush Java port

The application source is Java 17. There are no `.kt` files under `app/src`.

## What is ported

- Domain state machines, scoring, XP, streak, quests, achievements.
- Room entities/DAOs/database, DataStore settings and Spotify token storage.
- Repositories, Freesound sync, Spotify OAuth/playback, JobScheduler jobs.
- Foreground session service, sensors, grace/strike/token, notifications,
  audio/haptics, session snapshots.
- Share cards (pixel-identical), share text/audio.
- All screens: login, onboarding, timer, sounds, detail, history, summary,
  profile, sheets, custom views, adapters and ViewModels.
- Java application root, container, manifest and navigation graph.

## Compatibility

- `applicationId` and release signing key are unchanged from the Kotlin build.
- Room database `hush.db`, schema version 1 and the same columns/indices.
- DataStore files `hush_settings` and `spotify` keep the same keys.
- Notification channels/IDs and the Spotify redirect are unchanged.

The release APK is version `2.0` (`versionCode 2`). It is **signed with the
Android debug key** so it can install over the existing debug build without
losing data. Replace it with a production keystore before Play distribution.

## Verification

- `:app:assembleDebug`
- `:app:assembleRelease`
- Java unit tests pass.
- Foreground service flows were device-tested on the emulator.
- The release APK was installed over the existing Kotlin build on a CPH2747;
  level, XP, settings, Spotify connection and the Hush 2.0 version survived.
- Session history/achievements on that phone were empty before the upgrade, so
  that part of the upgrade path could not be re-verified there.

## Still needed for a production release

- Production keystore and Play Console configuration.
- Spotify OAuth/playback test with a real Premium account.
- Call/proximity/haptics hardware tests.
- Instrumented UI tests and a full Kotlin→Java upgrade test with populated
  history/achievements.
- Package names still carry the `javaport` suffix; renaming is cosmetic.
