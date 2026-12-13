"""Reject a misleading green build when required upstream source is missing."""
from pathlib import Path
import sys
root=Path(__file__).resolve().parents[1]
base=root/'TMessagesProj/src/main/java/uz/unnarsx/cherrygram'
required=['Extra.kt','chats/filters/MessagesFilterHelper.kt','chats/ui/MessageMenuHelper.kt','chats/ui/MessageMenuCompactView.kt','chats/ui/MessageMenuReactionsGlass.kt','core/ui/folders/FoldersHelper.kt']
missing=[]
for name in required:
 p=base/name
 if not p.exists() and not p.with_suffix('.java').exists(): missing.append(str(p.relative_to(root)))
if missing:
 print('BUILD BLOCKED: upstream public snapshot omits required implementation files:')
 print('\n'.join(missing))
 print('See KIRAXGRAM_BUILD.md. Removing entitlement checks does not restore missing code.')
 sys.exit(1)
print('Required source entry points exist; this is not a full compile check.')
