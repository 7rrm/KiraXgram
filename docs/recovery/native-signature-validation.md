# Missing native integrity sources: explicit independent replacement

GitHub run 49127818837 passed source inventory, SDK setup and native-cache setup. Its real Gradle build executed 330 tasks, then failed at `configureCMakeRelWithDebInfo[arm64-v8a]`: the public source ignores `jni/colorado` and `jni/security`. CMake includes `colorado/CMakeLists.txt`; `TgNetWrapper.cpp` includes both security headers and calls `maybeForceDisconnectOrUpdate` twice. Removing those calls or providing an empty target would hide the missing implementation.

## Implementation and boundaries

This change is a **new independent KiraXgram signature-pinning implementation**, not a claim to recover proprietary native source or to reproduce every upstream anti-hook/update action. It does not change Premium, donor lists, server authorizations or network keys. It never substitutes the original developer's certificate.

- Real `colorado` static library implements bounded APK Signature Scheme v2 certificate extraction and SHA-256 leaf-certificate pinning.
- APK extraction bounds every block and length, limits allocations to 16 MiB/64 KiB, handles EOF and EINTR, rejects malformed/duplicate v2 blocks and multiple signers, and leaves the source file offset unchanged through `pread`.
- Android itself verifies the installed APK's cryptographic signatures. This parser supplies an additional identity pin; it is **not a cryptographic APK-verifier replacement**.
- The expected application ID comes from `APP_PACKAGE`; the authorized public SHA-256 comes from the same operator setting used by BuildConfig. Both are CMake arguments, so key changes invalidate native configuration. CMake refuses missing/malformed identity; no accept-any/default certificate exists.
- Native JNI validation obtains ApplicationLoader's real Context, checks its package name, reads ApplicationInfo.sourceDir and validates the installed base APK's certificate directly. Minimal R8 keep rules protect the JNI class/field lookup.
- Existing `maybeForceDisconnectOrUpdate` call sites retain real failure behavior: on invalid/unreadable identity, pause that account's network and throw SecurityException (or preserve an already-pending JNI exception). The proprietary meaning of the retained numeric third argument is unknown and not claimed recovered. No unconditional success, dummy stub or fail-open branch is introduced.
- The optional C-compatible `check_signature()` scans open APK descriptors and returns a genuine pin result. JNI uses sourceDir instead, avoiding reliance on descriptor lifetime.
- A redundant second compilation of secure_validator.cpp in the tgnet static archive was removed; its real implementation remains in the final tmessages target.
- Missing skCrypter is restored from skadro's MIT-licensed source at pinned commit `7970de8acc01af5ecef044374c26ecb33b7cd069`, with the original license retained and only a Clang/GCC force-inline portability definition added.

## Validation

Ten host C++ regression tests cover authorized/wrong certificate pins, ZIP comments, absent/empty certificates, multiple signers, unknown/duplicate blocks, malformed lengths and truncated data. All pass. Tests use synthetic certificate bytes only in a temporary test header; those bytes never enter production CMake identity configuration.

The test setup additionally checks secure_validator JNI syntax against real JDK JNI headers plus a clearly local networking fixture, and executes skCrypter round-trip/clear operations. The production parser and verifier compile with C++17, Wall/Wextra/Werror and real host OpenSSL. This is **not** a complete NDK build or on-device test. Runtime behavior with APK splits, key rotation, device insets/menu interactions and native networking still requires real build/device validation.

CMake/GitHub fixes are verified separately through real workflow runs. No successful APK is claimed by these host tests.
