"""LOCAL-ONLY main transition collaborator fixtures after share preparation.
Not an app build: the production transition/animation classes use real Android,
while remaining Telegram collaborators here are test fixtures.
"""
from pathlib import Path
import sys
project=Path(__file__).resolve().parents[2]
base=project/'TMessagesProj/src/main/java'
src=Path(sys.argv[1]).resolve()/'src'
def put(path,text):
 p=src/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
def extend(path,marker,text):
 p=src/path;s=p.read_text();assert s.count(marker)==1;p.write_text(s.replace(marker,marker+text))
for name in ['MessageMenuTransitionMath','MessageMenuTransitionGeometry','MessageMenuTransitionFrame','MessageMenuTransitionAnimator','MessageMenuSpring','MessageMenuPressController']:
 path='uz/unnarsx/cherrygram/chats/ui/'+name+'.java'
 put(path,(base/path).read_text())
extend('org/telegram/messenger/ImageReceiver.java','public class ImageReceiver {','public int getBitmapWidth() {return 0;} public int getBitmapHeight() {return 0;} public int[] getRoundRadius() {return null;}')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public boolean isDocument() {return false;}')
p=src/'org/telegram/messenger/MessageObject.java';p.write_text(p.read_text().replace('public static class GroupedMessages {','public static class GroupedMessages {public boolean isDocuments;'))
