# Contributing to Kee Capsule

Thank you for helping. By taking part you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md),
and your contributions are licensed under the [Apache License 2.0](LICENSE) (see also
[TRADEMARKS.md](TRADEMARKS.md) for the name and artwork).

**Never paste passwords, notes or any database content into an issue, a pull request or a log.**
To report a security problem, follow [SECURITY.md](SECURITY.md) instead of opening an issue.

If you are planning a larger change, open an issue first so we can agree on it before you spend time
on it.

## Building

You need the JDK (version 17 or newer, for Gradle) and the Android SDK; Android Studio provides
both.

```bash
./gradlew :app:assembleDebug        # build a debug APK
./gradlew :app:installDebug         # build and install it on a connected phone or emulator
```

## Testing and linting

Run the same checks as CI before opening a pull request:

```bash
./gradlew :app:testDebugUnitTest          # unit tests (app/src/test)
./gradlew :app:lintDebug                  # Android Lint, which fails on any warning
./gradlew ktlintCheck                     # Kotlin style (ktlintFormat fixes most of it)
./gradlew :app:checkNoNetworkPermissions  # the release manifest must not contain INTERNET or ACCESS_NETWORK_STATE
```

Kotlin warnings fail the build, so fix them rather than ignore them.

A Gradle sync installs two git hooks, or you can install them with `./gradlew copyGitHooks`:

- `scripts/pre-commit.sh` runs ktlint and the unit tests before each commit. It runs Gradle outside
  Android Studio, so it needs `JAVA_HOME` set to a JDK, such as Android Studio's `jbr` folder.
- `scripts/commit-msg.sh` checks the commit message against the format below. CI runs the same script
  on pull request titles.

## Conventions

The full list is in [CLAUDE.md](CLAUDE.md), which applies to people as much as to the AI assistant
used on this project. In short:

- **British English** in comments, KDoc, strings and commit messages (grey, colour, centre).
- **Commits** follow [Conventional Commits](https://www.conventionalcommits.org) with a capitalised,
  imperative subject: `feat: Add search to the vault`, `fix: Keep the custom icon after saving`.
  At most 72 characters, with no full stop at the end. The types are `feat`, `fix`, `security`,
  `refactor`, `test`, `docs`, `ci`, `deps` and `chore`. Pull request titles follow the same format.
- **New UI is written in Jetpack Compose.** A component starts private in its feature folder
  (`ui/<feature>/`) and moves to `ui/components/` only when a second feature needs it. Every
  component in `ui/components/` has a private `@Preview` at the bottom of its file.
- **All user-visible text goes in `res/values/strings.xml`.**
- **Colours by name:** `KeeCapsuleTheme.colors.<name>`, never a hex value or
  `MaterialTheme.colorScheme`. A colour added to the light palette needs a dark value too.
- **Unit tests** are in `app/src/test` and named as sentences in backticks that say what should
  happen, one behaviour per test.
- Comment only what the code can't say: why, not what. No comments that restate the next line.
- Match the surrounding code: naming and the existing flat style.

## Security rules

The app holds passwords, so these are not optional:

- Never log, print or put in an exception message any password, note or database content.
- New windows (dialogs, bottom sheets, menus) must set `FLAG_SECURE`, because the activity's flag
  does not cover other windows. In Compose, build dialogs on `DialogCard` and menus on
  `OverflowMenu`, which set it already; a view-based window calls `applySecureFlag()`.
- Copy passwords and notes with the sensitive-clip flag and the existing clipboard clear.
- Search must never match passwords or notes.
- Do not add the `INTERNET` permission, or any library that does.

## Releasing

Releases are signed APKs on GitHub Releases, and F-Droid builds its own copy from the tag.

1. In `app/build.gradle.kts`, raise `versionCode` and set `versionName`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters at most).
3. Commit, then tag `v<versionName>` (for example `v1.0.0`) and push the tag. The release workflow
   refuses a tag that does not match `versionName`.

The workflow reads these repository secrets: `RELEASE_KEYSTORE_BASE64` (the keystore, base64
encoded), `RELEASE_KEYSTORE_PASSWORD` and `RELEASE_KEY_ALIAS`.

To build a signed APK locally, set `KEECAPSULE_KEYSTORE_PATH`, `KEECAPSULE_KEYSTORE_PASSWORD` and
`KEECAPSULE_KEY_ALIAS`, then run `./gradlew :app:assembleRelease`.
Without them the APK is unsigned. Never commit a keystore or a password.

## Pull requests

- Use the pull request template (Description, Changes, How to Test, Notes).
- Keep a pull request to one change, and make sure the checks above pass.
- Branding: do not add or change the app's name, icon or logos unless a maintainer asked for it.
