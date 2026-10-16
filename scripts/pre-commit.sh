#!/bin/bash

echo "Running git pre-commit hook."

echo "Running lint check..."
./gradlew ktlintCheck
if [ $? -ne 0 ]; then
    echo "Linting failed! Please fix formatting before committing."
    exit 1
fi
echo "Lint check passed."

echo "Doing unit tests..."
./gradlew testDebugUnitTest
if [ $? -ne 0 ]; then
    echo "Unit tests failed!"
    exit 1
fi
echo "Unit tests were successful."

echo "✅ All checks passed. Committing..."