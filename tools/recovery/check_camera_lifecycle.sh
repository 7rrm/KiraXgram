#!/usr/bin/env bash
# Narrow API typecheck only. Not an application build or a runtime lifecycle test.
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${CAMERA_API_JARS:?Set CAMERA_API_JARS to directory containing android.jar, lifecycle-common.jar, lifecycle-runtime.jar, annotation.jar}"
for name in android lifecycle-common lifecycle-runtime annotation; do
 test -s "$CAMERA_API_JARS/$name.jar"
done
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
javac -encoding UTF-8 -cp "$CAMERA_API_JARS/*" -d "$classes" \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/camera/CameraXLifecycle.java
printf '%s\n' 'PASS CameraXLifecycle API compilation (not a full Android build)'
