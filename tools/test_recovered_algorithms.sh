#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
javac -encoding UTF-8 -d "$classes" \
 TMessagesProj_LiquidGlass/src/main/java/org/telegram/liquidglass/catalog/BottomTabGeometry.java \
 tests/liquidglass/BottomTabGeometryTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/pillstack/ExchangeRateValues.java \
 tests/recovery/ExchangeRateValuesTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuTransitionMath.java \
 tests/recovery/MessageMenuTransitionMathTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuSpring.java \
 tests/recovery/MessageMenuSpringTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuScrollMath.java \
 tests/recovery/MessageMenuScrollMathTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuMediaFiles.java \
 tests/recovery/MessageMenuMediaFilesTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuTodoPolicy.java \
 tests/recovery/MessageMenuTodoPolicyTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuActionRouter.java \
 tests/recovery/MessageMenuActionRouterTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuVideoMath.java \
 tests/recovery/MessageMenuVideoMathTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/camera/CameraZoomMath.java \
 tests/recovery/CameraZoomMathTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/helpers/ExtraCountryResolver.java \
 tests/recovery/ExtraCountryResolverTest.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/filters/FilterTextEngine.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/profile/CGProfileMusicBeat.java \
 TMessagesProj/src/main/java/uz/unnarsx/cherrygram/profile/CGProfileGiftPhysics.java \
 tests/recovery/CGProfileGiftPhysicsTest.java \
 tests/recovery/FilterTextEngineTest.java tests/recovery/CGProfileMusicBeatTest.java
java -cp "$classes" org.telegram.liquidglass.catalog.BottomTabGeometryTest
java -cp "$classes" uz.unnarsx.cherrygram.pillstack.ExchangeRateValuesTest
java -cp "$classes" uz.unnarsx.cherrygram.chats.filters.FilterTextEngineTest
java -cp "$classes" uz.unnarsx.cherrygram.profile.CGProfileMusicBeatTest
java -cp "$classes" uz.unnarsx.cherrygram.profile.CGProfileGiftPhysicsTest
java -cp "$classes" uz.unnarsx.cherrygram.camera.CameraZoomMathTest

java -cp "$classes" uz.unnarsx.cherrygram.helpers.ExtraCountryResolverTest

java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuVideoMathTest

java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuActionRouterTest

java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuTodoPolicyTest

java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuMediaFilesTest

java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuScrollMathTest

java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuTransitionMathTest
java -cp "$classes" uz.unnarsx.cherrygram.chats.ui.MessageMenuSpringTest

# Noncredential APK detector operands; does not replace Android integration checks.
python3 tests/recovery/test_integrity_policy.py

# Host C++ tests of the actual APK certificate parser and signer pin, not Android runtime.
python3 tests/recovery/test_native_signature.py

# Operator identities and full extension-settings Arabic resource coverage.
python3 tests/recovery/test_arabic_settings.py

# Original APK spacer type/measurement contract (source guard, not device proof).
python3 tests/recovery/test_menu_spacer_contract.py
