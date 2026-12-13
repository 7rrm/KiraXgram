#!/usr/bin/env bash
# Narrow collaborator-fixture check. NOT a full app compile or rendering test.
set -euo pipefail
cd "$(dirname "$0")/../.."
if [[ $# -lt 1 ]]; then
  echo 'Usage: JAVA_HOME=/path/to/jdk21 bash tools/recovery/check_menu_api.sh "android.jar:annotation.jar[:kotlin-stdlib.jar]"' >&2
  exit 2
fi
classpath=$1
javac_bin=${JAVA_HOME:+$JAVA_HOME/bin/}javac
java_bin=${JAVA_HOME:+$JAVA_HOME/bin/}java
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT
for stage in popup video clone delegate photo media share transition main; do
  python tools/recovery/prepare_menu_${stage}_api_check.py "$scratch"
done
mapfile -t sources < <(find "$scratch/src" -name '*.java' -print)
"$javac_bin" -encoding UTF-8 -cp "$classpath" -d "$scratch/classes" "${sources[@]}" \
  tests/recovery/MessageMenuDelegatePolicyFixtureTest.java tests/recovery/MessageMenuCloneOwnerFixtureTest.java tests/recovery/MessageMenuMainApiFixture.java
"$java_bin" -cp "$scratch/classes:$classpath" \
  uz.unnarsx.cherrygram.chats.ui.MessageMenuDelegatePolicyFixtureTest
"$java_bin" -cp "$scratch/classes:$classpath" \
  uz.unnarsx.cherrygram.chats.ui.MessageMenuCloneOwnerFixtureTest
echo 'PASS narrow menu collaborator-fixture compilation; NOT a full Android build'
