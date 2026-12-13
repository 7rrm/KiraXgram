"""LOCAL-ONLY photo collaborator fixtures after popup/video/clone/delegate.
Reads the real PhotoViewer adapter interface; this is not a full Android build.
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
for name in ['MessageMenuArticleAdapter','MessageMenuPhotoProviders']:
 path='uz/unnarsx/cherrygram/chats/ui/'+name+'.java'
 put(path,(base/path).read_text())
real=(base/'org/telegram/ui/PhotoViewer.java').read_text()
a=real.index('public interface PageBlocksAdapter {');b=real.index('\n    }',a)+6
interface=real[a:b]
put('org/telegram/ui/PhotoViewer.java','''package org.telegram.ui;
import java.util.List;import java.io.File;import org.telegram.tgnet.*;import org.telegram.tgnet.tl.TL_iv;
public class PhotoViewer {'''+interface+'''
 public static PhotoViewer getInstance() {return null;}
 public void setParentActivity(android.app.Activity a,org.telegram.ui.ActionBar.Theme.ResourcesProvider p) {}
 public boolean openPhoto(int i,PageBlocksAdapter a,EmptyPhotoViewerProvider p) {return false;}
 public static class PlaceProviderObject {
 public int viewX,viewY;public android.view.View parentView;public Object animatingImageView;
 public org.telegram.messenger.ImageReceiver imageReceiver;
 public org.telegram.messenger.ImageReceiver.BitmapHolder thumb;public int[] radius;}
 public static class EmptyPhotoViewerProvider {
 public PlaceProviderObject getPlaceForPhoto(org.telegram.messenger.MessageObject m,TLRPC.FileLocation l,int i,boolean p,boolean c) {return null;}
 public void willHidePhotoViewer() {}}
}
''')
put('org/telegram/tgnet/tl/TL_iv.java','''package org.telegram.tgnet.tl;public class TL_iv {
 public static class RichMessage {} public static class PageBlock {}}
''')
extend('org/telegram/tgnet/TLRPC.java','public class TLRPC {','''
 public static class FileLocation {} public static class PhotoSize extends TLObject {public int size;}
 public static class Photo extends TLObject {public java.util.ArrayList<PhotoSize> sizes;}
''')
p=src/'org/telegram/tgnet/TLRPC.java';p.write_text(p.read_text().replace('public static class Document {}','public static class Document extends TLObject {public java.util.ArrayList<PhotoSize> thumbs;}').replace('public static class Message {','public static class Message {public org.telegram.tgnet.tl.TL_iv.RichMessage rich_message;'))
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','public static int getPhotoSize() {return 1280;}')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public RichMessageLayout richLayout;')
extend('org/telegram/messenger/ImageReceiver.java','public class ImageReceiver {','public static class BitmapHolder {} public BitmapHolder getBitmapSafe() {return null;} public int[] getRoundRadius(boolean b) {return null;}')
extend('org/telegram/ui/Cells/ChatMessageCell.java','public class ChatMessageCell extends BaseCell {','public org.telegram.messenger.ImageReceiver getPhotoImage(int i) {return null;} public int getTextX() {return 0;} public int getTextY() {return 0;}')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','public org.telegram.ui.ActionBar.Theme.ResourcesProvider getResourceProvider() {return null;}')
put('org/telegram/messenger/RichMessageLayout.java','''package org.telegram.messenger;
import org.telegram.tgnet.tl.TL_iv;public class RichMessageLayout {
 public void collectMediaBlocks(java.util.List<TL_iv.PageBlock> out) {}
 public ImageReceiver findMediaImageReceiver(TL_iv.PageBlock b,int[] offset) {return null;}}
''')
put('org/telegram/messenger/FileLoader.java','''package org.telegram.messenger;
import org.telegram.tgnet.*;public class FileLoader {
 public static TLRPC.PhotoSize getClosestPhotoSizeWithSize(java.util.ArrayList<TLRPC.PhotoSize> sizes,int side) {return null;}
 public static TLRPC.PhotoSize getClosestPhotoSizeWithSize(java.util.ArrayList<TLRPC.PhotoSize> sizes,int side,boolean min,TLRPC.PhotoSize ignore,boolean strip) {return null;}
 public static String getAttachFileName(TLObject o) {return null;}}
''')
put('org/telegram/ui/ArticleViewer.java','''package org.telegram.ui;
import org.telegram.tgnet.*;import org.telegram.tgnet.tl.TL_iv;
public class ArticleViewer {public static class WebPageUtils {
 public static boolean isVideo(TL_iv.RichMessage m,TL_iv.PageBlock b) {return false;}
 public static TLObject getMedia(TL_iv.RichMessage m,TL_iv.PageBlock b) {return null;}
 public static java.io.File getMediaFile(TL_iv.RichMessage m,TL_iv.PageBlock b) {return null;}}}
''')
p=src/'org/telegram/ui/Cells/ChatMessageCell.java';s=p.read_text().replace('import java.util.ArrayList;','import org.telegram.tgnet.tl.TL_iv;import java.util.ArrayList;');p.write_text(s)
path='uz/unnarsx/cherrygram/chats/ui/MessageMenuCellRefresher.java'
put(path,(base/path).read_text())
extend('org/telegram/ui/Cells/ChatMessageCell.java','public class ChatMessageCell extends BaseCell {','''

 public void setParentBounds(float t,int b) {}
 public void setVisiblePart(int p,int h,int v,float o,float t,int w,int ph,int bt,int bb,int p2) {}

 public void setMessageObject(org.telegram.messenger.MessageObject m,org.telegram.messenger.MessageObject.GroupedMessages g,boolean b,boolean t,boolean f) {}
 public boolean isFirstInChat() {return false;}
''')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public boolean forceUpdate;')
p=src/'org/telegram/ui/ChatActivity.java';s=p.read_text().replace('public static class ChatActivityAdapter {','public static class ChatActivityAdapter {public android.view.View updateRowWithMessageObject(org.telegram.messenger.MessageObject m,boolean i,boolean r) {return null;}');p.write_text(s)
put('org/telegram/ui/Cells/ChatMessageTransitionParams.java','''package org.telegram.ui.Cells;
public class ChatMessageTransitionParams {
 public boolean animateChange,wasDraw;public float animateChangeProgress,deltaBottom;
 public boolean supportChangeAnimation() {return true;} public boolean animateChange() {return false;}
 public void resetAnimation() {}}
''')

p=src/'org/telegram/ui/Cells/ChatMessageCell.java';p.write_text(p.read_text().replace('public TransitionParams getTransitionParams()','public ChatMessageTransitionParams getTransitionParams()'))
path='uz/unnarsx/cherrygram/chats/ui/MessageMenuPressAnimator.java'
put(path,(base/path).read_text())
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public boolean shouldDrawWithoutBackground() {return false;}')
extend('org/telegram/messenger/ImageReceiver.java','public class ImageReceiver {','public float getImageX2() {return 0;}')
extend('org/telegram/ui/Components/CubicBezierInterpolator.java','public class CubicBezierInterpolator implements android.animation.TimeInterpolator {','public static final CubicBezierInterpolator EASE_OUT=new CubicBezierInterpolator();')
p=src/'org/telegram/ui/Components/CubicBezierInterpolator.java';p.write_text(p.read_text().replace('implements android.animation.TimeInterpolator','implements android.view.animation.Interpolator'))
