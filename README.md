# Kee Capsule

An Android app for opening and editing KeePass (`.kdbx`) password databases. It has no internet
access: your database stays wherever you keep it, and the app never sends it anywhere.

## Screenshots

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Kee Capsule home">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Vault list with search, a group and an entry">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Entry details with copy buttons and a hidden password">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="200" alt="Password generator with a strength rating">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="200" alt="Setting up a one-time code">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/9.png" width="200" alt="Kee Capsule settings">
</p>

## Features

- **Your databases, your files.** Create a new database or open an existing one through Android's
  file picker, so it can live on the phone or with any app that provides files there. Recently
  opened databases are listed on the home screen.
- **Entries and groups.** Browse, add, edit, rename and delete entries and groups, with KeePass
  icons and custom icons.
- **Search** across entry titles, usernames and websites, and group names. Passwords and notes are
  never searched.
- **Quick copy** of a username or password straight from the list or the search results, and of
  any field from the entry itself.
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
- **No screenshots or screen recording.** Every window the app controls, dialogs, sheets and menus
  included, is marked secure, and the app's preview in the recent apps list is blank. The phone's
  own fingerprint or face prompt is a system window and is not the app's to mark.
- **Copied passwords and notes are marked sensitive**, so Android does not show them in its
  clipboard preview. The clipboard is cleared 15 seconds after copying, or as soon as the app is
  swiped away, with a notification while the clear is pending. Some phones, such as Xiaomi's,
  close the app completely when it is swiped away: locking it in the recent apps list keeps the
  clear working there.
- **Quick unlock keys stay in the phone's secure hardware** (Android Keystore). The app lock PIN
  is never stored, only a hash made with another Keystore key.
- **Backups are switched off**, so nothing is copied to Google Drive or to a new phone: you start
  afresh there.
- **Passwords stay protected in memory** (kotpass's protected values, as KeePass does) until you
  show or copy them.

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

The tests and the checks to run before a pull request are in [CONTRIBUTING.md](CONTRIBUTING.md).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for testing, the conventions and the security rules, and the
[Code of Conduct](CODE_OF_CONDUCT.md). To report a vulnerability, follow [SECURITY.md](SECURITY.md),
never a public issue. The [privacy policy](PRIVACY.md) is short: the app collects and sends nothing.

## Acknowledgements

Kee Capsule reads and writes databases with [kotpass](https://github.com/keemobile/kotpass), a Kotlin library for the KeePass format.

## Licence

The code is licensed under the [Apache License 2.0](LICENSE); see also [NOTICE](NOTICE). The names
"Kee Capsule" and "Naptime Studio" and the app's logos and icons are not covered by that licence: see
[TRADEMARKS.md](TRADEMARKS.md).
