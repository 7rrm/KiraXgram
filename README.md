# KiraXgram

Independent modified source snapshot based on [Cherrygram](https://github.com/arsLan4k1390/Cherrygram), tag11.7.0, commit254241cfe5aa1ee6b73c991c4cd6818cc2c932c4, and Telegram for Android. Not Cherrygram; not endorsed by its authors.

Original copyright notices, LICENSE and ADDITIONAL_TERMS.md are retained. See UPSTREAM_README.md. Source components retain their respective licenses.

## Status
Source import and arm64-only cached CI scaffold. **Not a working APK release yet.** Upstream excludes required implementation files, not just credentials. See KIRAXGRAM_BUILD.md. Paid-feature implementations have NOT been recovered or unlocked by this initial import. No fake placeholder implementations are supplied.

Badge/config repository: https://github.com/7rrm/KiraXgram-IDs . No Telegram IDs are published by this initial setup; no donor entitlement is granted. Linking these endpoints in the app remains a separate implementation task.

## CI
Manual/push build workflow targets only `:TMessagesProj_AppStandalone:assembleAfatStandalone`, arm64-v8a. Gradle dependency/build caches plus native ccache. Caches do not make the first build fast and no measured speedup is claimed. The required-source check intentionally fails until omitted code is supplied lawfully or reimplemented. Existing MeeroX v269 repository is untouched.
