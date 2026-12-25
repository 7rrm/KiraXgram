#!/usr/bin/env bash
# Builds hiddify-core.aar for ANDROID/ARM64 ONLY, from pinned sources, with checksum-verified toolchains.
# Provenance recorded in docs: hiddify-core@aabc19ac44a7137f9f809ca781a1a086116dd999 (+ submodule pins),
# Go 1.27.5 (sha256 from go.dev), NDK 27.2.12479018 (sdkmanager-verifed), Kotlin 2.4.10 (pinned by the
# upstream Makefile itself). No app sources are touched by this script.
set -euo pipefail

CORE_REPO="https://github.com/hiddify/hiddify-core"
CORE_SHA="aabc19ac44a7137f9f809ca781a1a086116dd999"
GO_VERSION="1.27.5"
NDK_PKG="27.2.12479018"
ABI="arm64"

WORK="${WORK:-$RUNNER_TEMP/corebuild}"
DIST="${DIST:-$GITHUB_WORKSPACE/dist}"
mkdir -p "$WORK" "$DIST"
cd "$WORK"

echo "::group::Go $GO_VERSION (sha256 checked against go.dev)"
GO_FILE="go${GO_VERSION}.linux-amd64.tar.gz"
GO_SHA=$(curl -fsSL "https://www.go.dev/dl/?mode=json&include=all" | python3 -c "
import json,sys
want='go${GO_VERSION}'; fn='${GO_FILE}'
for rel in json.load(sys.stdin):
    if rel['version']==want:
        for f in rel['files']:
            if f['filename']==fn:
                print(f['sha256']); break
")
test -n "$GO_SHA" || { echo "no published checksum for $GO_FILE"; exit 1; }
curl -fsSL --retry 3 -o go.tgz "https://dl.google.com/go/${GO_FILE}"
echo "$GO_SHA  go.tgz" | sha256sum -c -
tar -C "$WORK" -xzf go.tgz
export PATH="$WORK/go/bin:$PATH"
export GOTOOLCHAIN=local
go version
echo "go sha256 = $GO_SHA"
echo "::endgroup::"

echo "::group::Android NDK $NDK_PKG + platform 36 (verified by sdkmanager)"
sdkmanager --install "ndk;${NDK_PKG}" "platforms;android-36" "build-tools;36.0.0" >/dev/null
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/${NDK_PKG}"
grep -H Pkg.Revision "$ANDROID_NDK_HOME/source.properties"
test -s "$ANDROID_HOME/platforms/android-36/android.jar"
echo "::endgroup::"

echo "::group::sources at pinned SHAs (superproject + all submodules)"
git init -q repo && cd repo
git remote add origin "$CORE_REPO"
git fetch -q --depth 1 origin "$CORE_SHA"
git checkout -q FETCH_HEAD
git -c protocol.version=2 submodule update --init --recursive --depth 1 --jobs 4
test "$(git rev-parse HEAD)" = "$CORE_SHA"
git submodule status --recursive | tee "$DIST/core.submodules.txt"
echo "engine pin: $(git -C hiddify-sing-box rev-parse HEAD)"
echo "::endgroup::"

echo "::group::MASQUE + WARP registration present in the pinned engine (proof, not a run)"
grep -n "cloudflareclient.com" hiddify-sing-box/common/cloudflare/constant.go | tee "$DIST/core-proof-endpoints.txt"
grep -n "func (api \*CloudflareApi) EnrollKey" hiddify-sing-box/common/cloudflare/api.go | tee -a "$DIST/core-proof-endpoints.txt"
grep -n "with_masque" Makefile | tee -a "$DIST/core-proof-endpoints.txt"
grep -n "CreateIdentityOnly" v2/config/warp.go | tee -a "$DIST/core-proof-endpoints.txt"
echo "::endgroup::"

echo "::group::toolchain pinned by upstream (Kotlin via its Makefile)"
export CGO_ENABLED=1
make kotlinc
echo "::endgroup::"

echo "::group::build android/arm64 only (no other ABI, no iOS)"
TAGS=$(make -s print-TAGS | tr -d '\n')
OV=$(make -s print-SMALL_OVERLAY | tr -d '\n')
GF=$(make -s print-SMALL_GOFLAGS | tr -d '\n'); GF="${GF#-overlay=* }"
LD=$(make -s print-LDFLAGS | tr -d '\n'); LD="${LD//\$\{CODE_VERSION\}/}"
AL=$(make -s print-ANDROID_LDFLAGS | tr -d '\n')
echo "TAGS=$TAGS" | tee "$DIST/core-tags.txt"
mkdir -p bin
SING_FFI_OVERLAY="$OV" GOFLAGS="$GF -p=3" go tool sing-ffi build platform/ffi/ffi.json \
  --set "OUT=$PWD/bin" --set "TAGS=$TAGS" --set "LDFLAGS=$LD $AL" \
  --platform android --target "android/${ABI}"
echo "::endgroup::"

echo "::group::verify artifact"
AAR="bin/hiddify-core.aar"
test -s "$AAR" || { echo "AAR missing"; exit 1; }
cp -f "$AAR" "$DIST/hiddify-core.aar"
( cd "$DIST" && sha256sum hiddify-core.aar | tee hiddify-core.aar.sha256 )
unzip -l "$DIST/hiddify-core.aar" | tee "$DIST/hiddify-core.aar.contents.txt"
abis=$(unzip -l "$DIST/hiddify-core.aar" | awk '/jni\//{split($4,p,"/"); print p[2]}' | sort -u | tr '\n' ' ')
echo "ABIs in AAR: [$abis]"
[ "$abis" = "arm64-v8a " ] || { echo "unexpected ABIs: $abis"; exit 1; }
unzip -p "$DIST/hiddify-core.aar" classes.jar > "$DIST/classes.jar" 2>/dev/null || true
if [ -s "$DIST/classes.jar" ]; then
  unzip -l "$DIST/classes.jar" | awk '$4~/\.class$/{print $4}' | sed 's|/|.|g;s|\.class$||' | sort | tee "$DIST/classes.txt" | head -40
fi
echo "size_bytes=$(stat -c%s "$DIST/hiddify-core.aar")"
echo "::endgroup::"

echo "DONE_CORE_AAR"
