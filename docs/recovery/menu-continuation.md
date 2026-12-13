# Last required entrypoint: MessageMenuHelper (NOT integrated)

The original 17-entrypoint guard still intentionally fails for MessageMenuHelper.
Do not copy an uncompiled candidate into the app or disable the guard.

JADX 1.5.7 was fetched from its official release and verified by SHA-256
1755e4242ade71a077438723689f404079592ec7764a3a0572f98fef94ebcbf3.
Targeting classes5+6 avoids the known full-APK memory failure. This newer version
still produces type-inference errors for jw5, so upgrading alone does NOT fix it.

A targeted manual repair tool `repair_menu_method_candidates.py` now reconstructs
m485 (animation transforms/layer alpha/clip/video/reactions/window progress) and
m492 (message-to-copy translation, scale, crop bounds and corner radii). Its
output has valid Java grammar, zero unknown-type markers and no throwing
decompiler-stub bodies. It is **not application code** yet: obfuscated symbols,
custom clone/text-selection/video/menu containers and other decompiler joins
still need remapping/typechecking. Grammar is not a parity proof.

Raw method instructions are retained in evidence/menu-two-methods-dex.txt.
In particular the 0/1 Dalvik registers in the frame update are float constants,
not boolean/object locals; assigning 1065353216 as a float would be wrong.
The grouped-image branch uses half-width/height geometry and must not fall
through to the default translation/scale reset emitted by the decompiler.
These repairs still require detailed branch review and device rendering tests.

Additional APK dependency classes located/extracted for the next integration:
- ay5: live video handoff/rendering, classes6
- nw5: cloned chat/action cell, delegates, selection plumbing, classes6
- cy5: text-selection overlay, classes6
- bw5: popup background wrapper, classes6
- sv5: snapshot-view helper, classes3 (not classes5/6)

Some of those targeted outputs still report decompiler errors. They have NOT
been copied into the app and are NOT counted as implemented. More source can be
missing behind a single entrypoint; a 17/17 presence count alone would never
establish a build. Full app compile/native/device tests remain outstanding.
