#!/bin/bash

echo "Running git pre-commit hook."

# Gradle cannot start without a JDK, and its own error is easy to mistake for a lint failure.
if [ -z "$JAVA_HOME" ] && ! command -v java > /dev/null 2>&1; then
    echo "Java not found: set JAVA_HOME to a JDK, such as Android Studio's jbr folder."
    exit 1
fi

echo "Running lint check..."
./gradlew ktlintCheck
if [ $? -ne 0 ]; then
    echo "ktlintCheck failed: see the Gradle output above. ./gradlew ktlintFormat fixes most style problems."
    exit 1
fi
echo "Lint check passed."

echo "Doing unit tests..."
./gradlew testDebugUnitTest
if [ $? -ne 0 ]; then
    echo "Unit tests failed: see the Gradle output above."
    exit 1
fi
echo "Unit tests were successful."

echo "✅ All checks passed. Committing..."