# Build status and prerequisites

## Source snapshot
Cherrygram11.7.0 / Telegram13.4.6, pinned254241cfe5aa1ee6b73c991c4cd6818cc2c932c4. This is an ordinary independent repository, not a GitHub Fork. Git submodule commits and upstream licenses are retained.

## Blocking missing source
The public source omits Extra.kt, chats/filters/MessagesFilterHelper.kt, chats/ui/*, core/ui/folders/FoldersHelper.kt, camera controllers, profile/* and other files identified in upstream .gitignore. The initial checker lists key entry points, not every missing file. Build cannot honestly be claimed successful. Recover/reimplement required files before expecting an APK.

## CI secrets (never commit)
- KIRAX_KEYSTORE_B64: your own persistent signing keystore, base64
- KIRAX_STORE_PASSWORD, KIRAX_KEY_PASSWORD, KIRAX_KEY_ALIAS
- KIRAX_GOOGLE_SERVICES_B64: matching Firebase google-services.json if Firebase retained
- KIRAX_EXTRA_KT_B64: project-specific configuration only after the required Extra implementation is designed; do not reuse third-party private credentials
Use your own Telegram API credentials and services. No secrets or developer IDs are embedded by setup. Signing files are materialized under runner temp and removed at job end.

## Build scope
Arm64 only in app ABI filters and splits. Workflow produces one standalone APK if prerequisites compile. No armeabi-v7a/x86/universal job. Non-arm64 upstream prebuilt files are retained as source provenance, not build outputs.

Gradle caches use setup-gradle, native ccache uses actions/cache with source-based keys and restores prior compiler cache. No .cxx object-directory cache is shared across incompatible paths. Default GITHUB_TOKEN only reads contents; no write/publish permission needed for a build. Remote mirror-to-upstream workflow removed.

Public badge data is empty initially. Raw public data is readable by anyone and not itself proof of payment. Do not put access tokens or payment receipts there. Signed entitlement delivery/backend remains future work.

## Extra configuration update

Extra is now tracked as Extra.java. Do not supply an additional Extra.kt or use
the obsolete KIRAX_EXTRA_KT_B64 source-injection secret. See
[Extra recovery and deployment configuration](docs/recovery/extra.md) for required
operator-owned Telegram API identity, signing identity and audited integrity
policy settings. A preBuild verifier rejects missing configuration; source
presence is not a configured build. Original developer credentials are not used.
MessageMenuHelper is now recovered as Java. The source inventory passes, but no successful APK is claimed. See docs/recovery/menu-main-coordinator.md and docs/recovery/integrity-detector-policy.md for current verification scope.
