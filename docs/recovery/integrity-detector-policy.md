# Noncredential integrity detector operands recovered

## Scope

The former deployment blocker required a JSON object of opaque `Extra` name-array operands. Those operands are **not API credentials, signing identity, SMS identity or donor entitlement data**. This change recovers public detector strings from the official APK and supplies a reproducible checked-in default. No detector consumer, Premium gate, identity comparator or deployment verifier is removed or disabled.

Source: official Cherrygram 11.7.0 APK SHA256 `5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`, `classes6.dex`, class `Llk0;`, static initializer. `tools/recovery/recover_integrity_policy.py` validates this checksum and exports only twelve explicitly allowlisted fields. It deliberately never exports the original SMS/signing arrays or API identity.

## Operand groups and role audit

The retained `SamsungDatastore.kt` uses three shared filename operands, one additional filename, and two directory targets. The APK initializer groups corresponding literals as:

- shared filenames: `configs.cfg`, `deletedMessages.db`, `deletedMessages.db-journal`;
- additional filename: `AntiRecall.cfg`;
- directory targets: `Re-Telegram`, `TeleVip`.

The retained `KotlinFragmentsManager.kt` compares five drawer-label operands and combinations of the first three, and separately checks a lowercase/alphanumeric normalized marker. The APK initializer contains `Ghost`, `Mode`, the ghost emoji, `Кастомизация`, `Customisation`, and `trim` in the corresponding operand group. The normalized marker is directly traceable: `org/telegram/messenger/㕃.ᬕ(String)` calls `Llk0.ᣆ()`, which returns field `₵` containing `trim`. The folder getter pair in `org/telegram/messenger/Ẑ.<clinit>` returns fields `ᵄ` and `㔀`, containing the two directory targets. Other role names are adapted from retained consumer structure and initializer ordering; they are not a recovered obfuscator mapping file. Shared filename and five-label set matching do not depend on ordering, except the explicitly retained Ghost/Mode/emoji combinations.

Field-to-configuration mapping is explicit in the recovery script. UTF-16 surrogate normalization preserves the ghost emoji without leaking invalid Unicode to JSON/Gradle.

## Build wiring and overrides

`TMessagesProj/build.gradle` resolves an environment variable first, then a Gradle project property. Only the `KIRAX_INTEGRITY_POLICY` setting may fall back to `config/kirax-integrity-policy.json`. The **same resolver** feeds BuildConfig and the deployment verifier, avoiding a checked value different from the packaged value. An operator-provided policy still takes precedence.

There are no default API credentials, keystores, passwords, fingerprints or SMS hashes. All existing nonempty/schema checks remain enabled. A malformed or incomplete policy still fails verification. No placeholder/random detector strings were used to manufacture a passing check.

## Verification and current limitations

- Re-extraction from the checksum-verified APK generated all twelve operands.
- Five Python regression tests pass: exact schema, filename positives/negatives, label set, normalized marker and directory set.
- 474 previously recovered independent JVM assertions pass; unchanged source inventory passes 18 required entry points.
- This policy change has **not yet been exercised by a complete Gradle/APK run**. Fixture/inventory/test success is not APK success.
- Latest public GitHub run remains 49116872562 at old revision b2d7d82. Local push fails because GitHub authentication is unavailable; no newer remote build was triggered.

No private signing backup or API credential belongs in this public configuration or repository.
