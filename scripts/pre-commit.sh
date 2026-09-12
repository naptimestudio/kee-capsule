#!/bin/bash

echo "Running git pre-commit hook."

echo "Running lint check..."
./gradlew ktlintCheck
if [ $? -ne 0 ]; then
    echo "Linting failed! Please fix formatting before committing."
    exit 1
fi
echo "Lint check passed."

echo "Checking for code smells..."
./gradlew detekt
if [ $? -ne 0 ]; then
    echo "Code Smells detected! Check the report in build/reports/detekt."
    exit 1
fi
echo "No code smells detected."

echo "Doing unit tests..."
./gradlew testDebugUnitTest
if [ $? -ne 0 ]; then
    echo "Unit tests failed!"
    exit 1
fi
echo "Unit tests were successful."

echo "✅ All checks passed. Committing..."