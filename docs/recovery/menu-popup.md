# Message-menu popup container (APK bw5)

`MessageMenuPopupContainer` recovers the popup wrapper independently of the still-missing main helper. It is not wired into a replacement MessageMenuHelper yet.

Recovered behavior: themed material, rounded clipping, translated/scaled popup bounds, right-anchored swipe-back scaling, pre-draw invalidation, nested page background removal, radial selectors, gap tint and glass foreground. Retained project APIs were checked directly in ActionBarPopupWindow.java, PopupSwipeBackLayout.java and ItemOptions.java. The invalid JADX assignment of a View to a popup-layout variable was replaced with an instanceof check before casting.

DEX verification in classes4.dex:
- Theme obfuscated `Ⳁ()` calls the active theme dark predicate and XORs it with 1. Thus it means `isCurrentThemeDay()`, not dark.
- Popup layout obfuscated `መ()` walks visible children and updates first/last radial selectors; it maps to `updateRadialSelectors()`.
- Main helper candidate gap tint method is `Theme.multAlpha(Theme.getColor(key_actionBarDefaultSubmenuItem, provider), isCurrentThemeDay() ? 0.1f : 0.06f)`.

Checks performed:
- `prepare_menu_popup_api_check.py .cache/menu-popup-check` followed by javac against the real Android 36 jar: PASS (deprecated background API warning only).
- Telegram and material collaborators in this narrow check are explicitly LOCAL FIXTURES. This proves Java/Android signature compatibility only, not real project linkage.
- Existing algorithm suite remains 85 passing assertions. These are NOT popup rendering tests.

No full Gradle build, APK, device rendering test, or main-menu integration is claimed. Remaining collaborators: selection controller, cell clone bridge, grouped-message snapshot, video handoff, then main helper and full Android verification.

A diagnostic extraction of unqualified `㰞` from classes2 selected an unrelated class and must NOT be used as selection-helper evidence. Resolve the fully-qualified selection type from the cy5 DEX descriptor before further extraction.
