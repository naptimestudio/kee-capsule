# Security policy

## Reporting a vulnerability

Please report security problems **privately**, using GitHub's private vulnerability reporting:
open the **Security** tab of this repository and choose **Report a vulnerability**.

**Never report a vulnerability in a public issue, a pull request or a discussion**, and never
include real passwords, notes or database files in a report. A small test database with made-up
data is enough to show a problem.

## What counts as a security issue

- Passwords, notes or other database content leaking: to logs, the clipboard beyond its clear
  time, screenshots or screen recordings, backups, or other apps.
- Getting past the app lock, quick unlock or the automatic lock.
- A weakness in how databases are opened, saved or protected in memory.
- The app gaining a network permission or sending any data off the phone.
- A window that can be captured because it does not set `FLAG_SECURE`.

## What does not count

- A phone that is rooted, or already compromised by malware.
- Someone with the phone in hand while the database is open and unlocked.
- Problems in the KeePass (KDBX) format itself, or in other apps: report those upstream.
- Features that are not implemented yet, such as key files (these are ordinary feature requests).

## What to expect

- We aim to acknowledge your report within 7 days.
- We will tell you whether we consider it a vulnerability, and keep you updated while we fix it.
- Fixes are released for the latest version only.
- We will agree a date with you before publishing details, and credit you if you want to be named.

This is a small volunteer project, so these are goals, not guarantees. Thank you for reporting
responsibly.
