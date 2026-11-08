# Kee Capsule

An Android app for opening and editing KeePass (`.kdbx`) password databases. It has no internet
access: your database stays wherever you keep it, and the app never sends it anywhere.

## Features

- **Your databases, your files.** Create a new database or open an existing one through Android's
  file picker, so it can live on the phone or with any app that provides files there. Recently
  opened databases are listed on the home screen.
- **Entries and groups.** Browse, add, edit, rename and delete entries and groups, with KeePass
  icons and custom icons.
- **Search** across entry titles, usernames and websites, and group names. Passwords and notes are
  never searched.
- **Password generator** with a choice of length and character sets, and a strength rating for any
  password you type.
- **Quick unlock** with your fingerprint, face or the phone's own lock, instead of typing the
  master password each time.
- **Automatic locking** when the app has been in the background for a while: immediately, or after
  30 seconds, 1 minute or 5 minutes.
- **App lock**: an optional PIN of its own, asked for whenever the app opens.
- Light and dark themes, or follow the system.

Databases are unlocked with a master password; key files are not supported yet.

## Privacy and security

- **No internet permission.** The release build is checked on every pull request to make sure no
  library adds it.
- **No screenshots or screen recording.** Every window, dialogs and sheets included, is marked
  secure, and the app's preview in the recent apps list is blank.
- **Copied passwords and notes are marked sensitive**, so Android does not show them in its
  clipboard preview. The clipboard is cleared 15 seconds after copying, or as soon as the app is swiped
  away, with a notification while the clear is pending. Some phones, such as Xiaomi's, close the
  app completely when it is swiped away: locking it in the recent apps list keeps the clear
  working there.
- **Quick unlock keys stay in the phone's secure hardware** (Android Keystore). The app lock PIN
  is never stored, only a hash made with another Keystore key.
- **Quick unlock and the app lock are left out of backups**, since their Keystore keys cannot be
  backed up: both start afresh on a new phone.

## Requirements

Android 8.0 (API 26) or newer. Quick unlock needs a fingerprint or face unlock set up on the
phone; from Android 11, the phone's PIN, pattern or password works too.

## Building

You need the JDK (version 17 or newer, for Gradle) and the Android SDK; Android Studio provides
both. Then:

```bash
./gradlew :app:assembleDebug        # build a debug APK
./gradlew :app:installDebug         # build and install it on a connected phone or emulator
```

Before opening a pull request, run the same checks as CI:

```bash
./gradlew :app:testDebugUnitTest    # unit tests
./gradlew :app:lintDebug            # Android Lint, which fails on any warning
./gradlew ktlintCheck               # Kotlin style (ktlintFormat fixes most of it)
./gradlew :app:checkNoNetworkPermissions
```

Kotlin warnings fail the build, so fix them rather than ignore them.

## Contributing

The conventions (code layout, naming, colours, British English, commit messages and the security
rules) are in [CLAUDE.md](CLAUDE.md), which applies to people as much as to the AI assistant.
In short:

- New UI is written in Jetpack Compose.
- Commits follow [Conventional Commits](https://www.conventionalcommits.org) with a capitalised,
  imperative subject, such as `fix: Keep the custom icon after saving`.
- Pull requests use the template in `.github/pull_request_template.md`.

A Gradle sync installs a pre-commit hook (`scripts/pre-commit.sh`) that runs ktlint and the unit
tests before each commit. You can also install it with `./gradlew copyPreCommitHook`.

## Acknowledgements

Kee Capsule reads and writes databases with [kotpass](https://github.com/keemobile/kotpass), a Kotlin library for the KeePass format.
