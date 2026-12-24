#!/usr/bin/env bash
# Checks a commit message (or PR title) against the rules in CONTRIBUTING.md.
#
# A Gradle sync installs it as a git hook, or run ./gradlew copyGitHooks.
# CI runs this same script on PR titles, so the rules live in one place.
set -euo pipefail

# First line that isn't blank or a git comment.
subject="$(grep -m 1 -vE '^(#|[[:space:]]*$)' "$1" || true)"

# Git's own generated messages are fine as they are.
case "$subject" in
  "Merge "* | "Revert "* | "fixup! "* | "squash! "* | "amend! "*) exit 0 ;;
esac

types='feat|fix|security|refactor|test|docs|ci|deps|chore'
pattern="^($types)(\([a-z0-9-]+\))?!?: [^ ].*[^.]$"

fail() {
  echo "✗ $1" >&2
  echo "  got:      $subject" >&2
  echo "  expected: <type>(<optional scope>): <summary>, e.g. 'feat: Add search to the vault'" >&2
  echo "  types:    ${types//|/, }" >&2
  echo "  The summary has no full stop at the end." >&2
  echo "  See CONTRIBUTING.md." >&2
  exit 1
}

[[ "$subject" =~ $pattern ]] || fail "Doesn't follow the commit format."
(( ${#subject} <= 72 )) || fail "Longer than 72 characters (${#subject})."
