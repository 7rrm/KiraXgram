# Extra: public functionality recovered, deployment identity separated

APK `Llk0;` (classes6.dex) is the missing Extra object. `Lw0h;` in classes3.dex
is the already-retained `helpers/UserHelper.java`, not a second missing class.
The recovered application implementation is Java (supported by the source guard
and Kotlin/Java consumers), with INSTANCE, constants and both country overloads.

## Restored behavior

- Countries asset parsed lazily; invalid rows discarded; non-digit characters
  removed; LONGEST calling-code prefix chosen. Shared 1/7/599 codes select US,
  RU/KZ (6 or 7), and BQ/CW (9), then fall back to the first matching row.
- Country comes from Telegram peer settings before phone inference; hidden-country
  callers return no suffix; localized country+flag rendering uses retained APIs.
- DC comes from chat photo, user photo, full profile/personal/fallback photos in
  that order. Country suffix for a null phone and unknown-DC rendering remain.
- Registration dates use peer registration_month or existing UserHelper estimate;
  chat dates distinguish membership (`ChatObject.isInChat`, checked in DEX), NOT
  channel-vs-group. Birthday delegates to the existing identical UserHelper body.
- Existing public upstream list URLs, cache filenames (including the original
  marketplace spelling), blocked-message link and verification marker retained.
  No donor IDs, bypass branches or unconditional entitlement success are added.

Selected NON-CREDENTIAL DEX instructions: evidence/extra-profile-functions-dex.txt.
The original API credentials and opaque deployment identity strings are NOT
committed. getAppID/getAppHash deliberately require the operator's own values.

## Explicit adaptation, not APK parity

The original deployment-specific integrity string mapping is NOT established for
the unused/opaque name arrays. Rather than guess, copy a third-party signing
identity, use empty strings or disable the existing checks, these now come from
an explicit operator-owned integrity policy. This is a configuration adaptation,
not a claim those opaque constants were recovered. APP_ARRAY identifies the
independent app as KiraXgram; signing fingerprint and SMS signature must match its
own signing key. Detector consumers in KotlinFragmentsManager/SamsungDatastore
are unchanged; no Premium/donation gate was removed. Public badge backend
migration to KiraXgram-IDs remains separate and is NOT silently enabled here.

The source file is implemented, but a configured deployable build is still
blocked until these genuine operator-owned settings are supplied:

- KIRAX_TELEGRAM_API_ID and KIRAX_TELEGRAM_API_HASH, from the operator's Telegram app.
- KIRAX_SIGNING_SHA256 and KIRAX_SMS_HASH, for the operator's own signing identity (SHA-256: 64 hex digits, optional colon separators; normalized to uppercase for the retained fingerprint comparator).
- KIRAX_INTEGRITY_POLICY, a JSON object of nonempty literal detection values:
  Name_Arr, Name_Arr2, Name_Arr3, Name_ArrTwo, Name_ArrTwo1 through Name_ArrTwo6,
  XName_Arr, XName_ArrTwo. Audit those consumers when defining the project policy;
  values are literal contains/equality operands, not regexes. Empty strings are
  forbidden (contains("") would match everything). Never use dummy values to
  manufacture a passing build. This unresolved configuration is NOT a success.

Pass values as environment variables, local private Gradle properties or CI
secrets of the same names. They are compiled into BuildConfig; application API
identity is not a server secret vault. Do not commit private credentials. The
preBuild deployment-verification task fails before packaging when values are
absent/invalid. The former executable Extra.kt secret-injection route was removed
to prevent duplicate definitions and private source being mistaken for recovery.

## Validation scope

17 new executable country-resolution assertions pass (85 total algorithm
assertions). javac21 compiles real Extra, ExtraCountryResolver and retained real
UserHelper against Android36 plus explicitly LOCAL-ONLY Telegram/Kotlin/config
fixtures. Actual field/method signatures were checked against retained sources.
No full Gradle build, live country UI, calendar intent, authenticated API call or
entitlement/backend test has run. No APK is claimed. Fixture generator:
prepare_controller_api_check.py SCRATCH then prepare_extra_api_check.py SCRATCH.

## Detector recovery follow-up

The twelve noncredential name-array detector literals have now been recovered
from the checksum-verified APK and audited against the retained consumers.
`config/kirax-integrity-policy.json` is the public default; an operator override
still takes precedence. See `integrity-detector-policy.md` for the field allowlist,
role-mapping evidence and limits. The earlier unresolved-policy statement above
is historical. API/signing/SMS identity must still belong to the independent
project. A full Gradle/APK validation of this follow-up remains pending.
