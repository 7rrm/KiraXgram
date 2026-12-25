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
# Verified on 2026-12-25 against https://go.dev/dl/?mode=json&include=all (linux-amd64 entry).
GO_SHA_PIN="174b28eaedab04ef98bf14ee72d24122d14f66fcde618c76028b61d9f88fff91"
# Best-effort live cross-check: runner DNS may not resolve go.dev, so a lookup failure is not fatal.
GO_SHA_LIVE=$(curl -fsSL --max-time 30 "https://go.dev/dl/?mode=json&include=all" 2>/dev/null | python3 -c "
import json,sys
want='go${GO_VERSION}'; fn='${GO_FILE}'
try:
    for rel in json.load(sys.stdin):
        if rel['version']==want:
            for f in rel['files']:
                if f['filename']==fn:
                    print(f['sha256']); break
            break
except Exception:
    pass
" || true)
if [ -n "${GO_SHA_LIVE:-}" ]; then
  echo "live go.dev checksum: $GO_SHA_LIVE"
  [ "$GO_SHA_LIVE" = "$GO_SHA_PIN" ] || { echo "checksum mismatch vs go.dev"; exit 1; }
else
  echo "go.dev lookup unavailable on this runner; using the pinned checksum"
fi
GO_SHA="$GO_SHA_PIN"
curl -fsSL --retry 3 -o go.tgz "https://dl.google.com/go/${GO_FILE}"
echo "$GO_SHA  go.tgz" | sha256sum -c -
tar -C "$WORK" -xzf go.tgz
export PATH="$WORK/go/bin:$PATH"
export GOTOOLCHAIN=local
go version
echo "go sha256 = $GO_SHA"
echo "::endgroup::"

echo "::group::Android NDK $NDK_PKG + platform 36 (verified by sdkmanager)"
yes 2>/dev/null | sdkmanager --licenses >/dev/null 2>&1 || true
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

echo "::group::X5 addition: the ChangeHiddifySettings export (one new file, nothing of upstream edited)"
# The app cannot tell this core that it is a VPN without it: enable-tun lives in the Hiddify options,
# which the FFI used not to expose at all (see the header of the file itself).
X5_FFI="$GITHUB_WORKSPACE/core-aar/ffi/x5_hiddify_settings.go"
test -s "$X5_FFI"
cp -f "$X5_FFI" platform/ffi/x5_hiddify_settings.go
# gofmt and a compile of the package alone: a syntax error here is far cheaper to find before a
# cross-compiled build of the whole core.
gofmt -l platform/ffi/x5_hiddify_settings.go | tee "$DIST/core-x5-fmt.txt"
test ! -s "$DIST/core-x5-fmt.txt"
go vet ./platform/ffi/ 2>&1 | tee "$DIST/core-vet.txt" || true
grep -n "func ChangeHiddifySettings" v2/hcore/buildconfighelper.go | tee "$DIST/core-x5-proof.txt"
grep -n "enable-tun" v2/config/hiddify_option.go | tee -a "$DIST/core-x5-proof.txt"
grep -n "if hopt.EnableTun" v2/config/builder.go | tee -a "$DIST/core-x5-proof.txt"
echo "x5_ffi_file=$(sha256sum platform/ffi/x5_hiddify_settings.go | cut -d' ' -f1)" | tee "$DIST/core-x5-patch.txt"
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
abis=$(unzip -l "$DIST/hiddify-core.aar" | awk '/jni\//{split($4,p,"/"); if (p[2]!="") print p[2]}' | sort -u | paste -sd, -)
echo "ABIs in AAR: [$abis]"
[ "$abis" = "arm64-v8a" ] || { echo "unexpected ABIs: $abis"; exit 1; }
printf 'abi=%s\ncore_sha=%s\nengine_sha=%s\ngo_sha=%s\nndk=%s\n' "$abis" "$CORE_SHA" "$(git -C "$WORK/repo/hiddify-sing-box" rev-parse HEAD)" "$GO_SHA" "$NDK_PKG" > "$DIST/core-aar.provenance.txt"
du -b "$DIST/hiddify-core.aar" | cut -f1 > "$DIST/hiddify-core.aar.bytes"
cat "$DIST/core-aar.provenance.txt" "$DIST/hiddify-core.aar.bytes"
unzip -p "$DIST/hiddify-core.aar" classes.jar > "$DIST/classes.jar" 2>/dev/null || true
if [ -s "$DIST/classes.jar" ]; then
  unzip -l "$DIST/classes.jar" | awk '$4~/\.class$/{print $4}' | sed 's|/|.|g;s|\.class$||' | sort | tee "$DIST/classes.txt" | head -40
fi
# The gate: the whole point of this build is that the generated interface can say "this is a VPN".
# sing-ffi emits one Kotlin function per exported Go function, so the name has to be in the class
# file's constant pool. If it is not, the app would build happily and then never get a tunnel.
if [ -s "$DIST/classes.jar" ]; then
  mkdir -p "$DIST/k" && unzip -q -o "$DIST/classes.jar" -d "$DIST/k"
  if command -v javap >/dev/null 2>&1; then
    javap -cp "$DIST/k" com.hiddify.core.HiddifyCoreKt | tee "$DIST/core-api.txt"
  else
    strings "$DIST/k/com/hiddify/core/HiddifyCoreKt.class" > "$DIST/core-api.txt"
  fi
  grep -q "changeHiddifySettings" "$DIST/core-api.txt" || {
    echo "FAIL: the AAR has no changeHiddifySettings — the X5 export was not bound"; exit 1; }
  echo "core-api: changeHiddifySettings present"
else
  echo "FAIL: no classes.jar in the AAR, can not check the exported API"; exit 1
fi
printf 'x5_patched=yes\nx5_ffi_sha=%s\n' "$(sha256sum "$WORK/repo/platform/ffi/x5_hiddify_settings.go" | cut -d' ' -f1)" >> "$DIST/core-aar.provenance.txt"
echo "size_bytes=$(stat -c%s "$DIST/hiddify-core.aar")"
echo "::endgroup::"

echo "DONE_CORE_AAR"
