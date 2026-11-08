# Privacy policy

*Last updated: 8 November 2026*

Kee Capsule is an app for opening and editing KeePass (`.kdbx`) password databases.

## In short

**Kee Capsule collects nothing and sends nothing.** The app has no internet permission, so it
cannot send data anywhere, even by mistake. It has no accounts, no analytics, no advertising and no
crash reporting.

## What the app stores on your phone

- **Recently opened databases:** the name and the file location of each database you opened, so the
  home screen can list them. The databases themselves stay where you keep them; the app does not
  copy them.
- **Settings:** your theme and the automatic lock delay.
- **Quick unlock, if you switch it on:** your master password for that database, encrypted with a
  key held in the phone's secure hardware (Android Keystore). It is released only after your
  fingerprint, face or the phone's own lock.
- **App lock, if you switch it on:** a hash of your PIN (never the PIN itself), a count of failed
  attempts and when the last one happened.

All of this stays inside the app's private storage on the phone. Uninstalling the app removes it.

## Backups

The app switches Android's backups off, so none of the above is copied to Google Drive, to another
phone or anywhere else. On a new phone you start afresh: open your databases again from their files.

## Files you open

When you open or save a database, the app reads or writes the file you chose through Android's file
picker. If that file is on a service such as a cloud drive, that other app handles it under its own
privacy policy; Kee Capsule itself does not connect to it.

## Clipboard

When you copy something, the app clears the clipboard 15 seconds later, or as soon as the app is
swiped away. Passwords and notes are also marked as sensitive, so Android does not show them in
its clipboard preview. Other apps on your phone may be able to read the clipboard while it is there.

## Permissions

The app asks for these permissions:

- **Biometrics and fingerprint**, for quick unlock with your fingerprint, face or the phone's own
  lock. Older versions of Android call it the fingerprint permission.
- **Notifications and a foreground service**, to show that the clipboard is about to be cleared,
  and to clear it even when the app is closed.

It has no internet permission.

## Children

The app is not aimed at children and collects no data about anyone.

## Changes

If this policy changes, the new version will be published here with a new date.

## Contact

For questions, open an issue in this repository. Do not include passwords or database content.
Security problems should be reported as described in [SECURITY.md](SECURITY.md).
