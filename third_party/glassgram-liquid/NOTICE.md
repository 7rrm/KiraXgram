# Aras glass and Glassgram selector integration

Base: 7rrm/KiraXgram branch الشريط-العلوي at 51c5a8c5345ca8156fe8a7801933d8d20ead03df.
Aras lens/tint: 7rrm/ArasGramV3 dev at c738ca676f233562d6e2dae5b5894a61f1269f20.
Magnifying tab selector: shashachkaaa/Glassgram at 748043c90bc446930c50148210eb3df6456b5ff4,
using Kyant0/AndroidLiquidGlass backdrop 2.0.2/shapes 1.2.1 (Apache-2.0).

This is a selective integration, not a merge of the prior Glassgram branch.
Shared native glass retains X5 glare controls and receives Aras lens/tint plus a
separate 0.6dp perimeter. The bottom bar and fitting folder tabs use the catalog
magnifying selector, without the catalog outer material (native Aras remains).
X5 bottom search, hidden default folder, emoticons and unread banner are retained.
Like the donor, editing, overflow/long labels, unread banners, unsupported devices,
and disabled liquid-glass power settings retain the original folder list.

Preserve GPL project licenses and existing author/source comments. The Glassgram
project license is included in this directory. Physical-device testing remains required.
