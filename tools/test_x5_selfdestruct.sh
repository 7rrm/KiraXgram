#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
mapfile -t tests < <(find tests/selfdestruct -name '*.java' -print | sort)
javac -encoding UTF-8 -d "$classes" \
  TMessagesProj/src/main/java/uz/unnarsx/cherrygram/selfdestruct/X5SelfDestructConfig.java \
  TMessagesProj/src/main/java/uz/unnarsx/cherrygram/selfdestruct/X5SelfDestructEligibility.java \
  TMessagesProj/src/main/java/uz/unnarsx/cherrygram/selfdestruct/X5SaveBurnState.java \
  TMessagesProj/src/main/java/uz/unnarsx/cherrygram/selfdestruct/X5VerifiedMediaCopy.java \
  "${tests[@]}"
java -cp "$classes" uz.unnarsx.cherrygram.selfdestruct.X5SelfDestructConfigTest
java -cp "$classes" uz.unnarsx.cherrygram.selfdestruct.X5SelfDestructEligibilityTest
java -cp "$classes" uz.unnarsx.cherrygram.selfdestruct.X5SaveBurnStateTest
java -cp "$classes" uz.unnarsx.cherrygram.selfdestruct.X5VerifiedMediaCopyTest
