# Aras glass and Glassgram bottom-tab selector

Base: 7rrm/KiraXgram branch الشريط-العلوي at 51c5a8c5345ca8156fe8a7801933d8d20ead03df.
Aras lens/tint: 7rrm/ArasGramV3 dev at c738ca676f233562d6e2dae5b5894a61f1269f20.
Magnifying bottom-tab selector: shashachkaaa/Glassgram at 748043c90bc446930c50148210eb3df6456b5ff4,
using Kyant0/AndroidLiquidGlass backdrop 2.0.2/shapes 1.2.1 (Apache-2.0).

This is a selective integration, not a merge of the prior Glassgram branch.
The shared native renderer keeps Aras refraction/tint but removes its shader rim
lighting. Its thin directional highlight adapts backdrop-android 2.0.2
DefaultHighlightShaderString (45-degree/falloff formula, clipped half-dp stroke)
as used by Glassgram Highlight.Default. Source copyright is retained in the raw
shader. This is a native adaptation, not the entire Compose highlight renderer.

Only the bottom navigation uses the magnifying catalog drop. Folder tabs and
their DialogsActivity integration are restored byte-for-byte to the X5 base.
Folder proxy views, watchers, scrolling liquid selector and folder-only adapter
APIs have been removed. X5 folder editing, icons, unread banner, hidden default
folder and original scrolling are retained. Native folders still benefit from
the shared Aras material/directional highlight when liquid glass is enabled.

Preserve project GPL licenses and existing author/source comments. The Glassgram
project license accompanies this notice. Compose/backdrop remain required by the
bottom-tab selector; the legacy fingerprint bridge remains required by SDK 37.
Physical-device testing remains required before release.
