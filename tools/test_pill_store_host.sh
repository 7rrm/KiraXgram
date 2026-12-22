#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/android/content" "$tmp/org/telegram/messenger" "$tmp/classes"
cat > "$tmp/android/content/SharedPreferences.java" <<'JAVA'
package android.content;
public interface SharedPreferences { String getString(String k,String d); boolean getBoolean(String k,boolean d); Editor edit(); interface Editor { Editor putString(String k,String v); Editor putBoolean(String k,boolean v); void apply(); } }
JAVA
cat > "$tmp/org/telegram/messenger/ApplicationLoader.java" <<'JAVA'
package org.telegram.messenger;
import android.content.SharedPreferences;
public class ApplicationLoader { public static final Context applicationContext=new Context(); public static class Context { public SharedPreferences prefs; public SharedPreferences getSharedPreferences(String s,int n){return prefs;} } }
JAVA
javac -d "$tmp/classes" "$tmp/android/content/SharedPreferences.java" "$tmp/org/telegram/messenger/ApplicationLoader.java" TMessagesProj/src/main/java/uz/unnarsx/cherrygram/pillstack/X5PillStore.java TMessagesProj/src/main/java/uz/unnarsx/cherrygram/pillstack/PillSwipeMath.java tests/recovery/PillStackStoreTest.java tests/recovery/PillSwipeMathTest.java
java -cp "$tmp/classes" uz.unnarsx.cherrygram.pillstack.PillStackStoreTest
java -cp "$tmp/classes" uz.unnarsx.cherrygram.pillstack.PillSwipeMathTest
