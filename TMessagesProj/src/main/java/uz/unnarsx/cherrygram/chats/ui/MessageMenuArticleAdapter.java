/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of nw5$ᾀ$ະ. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import java.io.File;
import java.util.List;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.ui.ArticleViewer;
import org.telegram.ui.PhotoViewer;

/** PhotoViewer adapter for rich-message media opened from the menu clone. */
final class MessageMenuArticleAdapter implements PhotoViewer.PageBlocksAdapter {
    private final TL_iv.RichMessage message;
    private final List<TL_iv.PageBlock> blocks;

    MessageMenuArticleAdapter(TL_iv.RichMessage message, List<TL_iv.PageBlock> blocks) {
        this.message = message;
        this.blocks = blocks;
    }

    private boolean valid(int index) { return index >= 0 && index < blocks.size(); }
    @Override public int getItemsCount() { return blocks.size(); }
    @Override public TL_iv.PageBlock get(int index) { return blocks.get(index); }
    @Override public List<TL_iv.PageBlock> getAll() { return blocks; }
    @Override public Object getParentObject() { return message; }
    @Override public boolean isVideo(int index) {
        return valid(index) && ArticleViewer.WebPageUtils.isVideo(message, blocks.get(index));
    }
    @Override public TLObject getMedia(int index) {
        return valid(index) ? ArticleViewer.WebPageUtils.getMedia(message, blocks.get(index)) : null;
    }
    @Override public File getFile(int index) {
        return valid(index) ? ArticleViewer.WebPageUtils.getMediaFile(message, blocks.get(index)) : null;
    }
    @Override public String getFileName(int index) {
        // JADX incorrectly typed this local PhotoSize, even though it can hold any TLObject.
        TLObject media = getMedia(index);
        if (media instanceof TLRPC.Photo) {
            media = FileLoader.getClosestPhotoSizeWithSize(((TLRPC.Photo) media).sizes, AndroidUtilities.getPhotoSize());
        }
        return FileLoader.getAttachFileName(media);
    }
    @Override public TLRPC.PhotoSize getFileLocation(TLObject media, int[] size) {
        if (media instanceof TLRPC.Photo) {
            TLRPC.PhotoSize full = FileLoader.getClosestPhotoSizeWithSize(((TLRPC.Photo) media).sizes,
                    AndroidUtilities.getPhotoSize());
            if (full != null) {
                size[0] = full.size == 0 ? -1 : full.size;
                return full;
            }
            size[0] = -1;
        } else if (media instanceof TLRPC.Document) {
            TLRPC.Document document = (TLRPC.Document) media;
            TLRPC.PhotoSize thumb = FileLoader.getClosestPhotoSizeWithSize(document.thumbs, 320, false, null, true);
            if (thumb == null) thumb = FileLoader.getClosestPhotoSizeWithSize(document.thumbs, 90);
            if (thumb != null) {
                size[0] = thumb.size == 0 ? -1 : thumb.size;
                return thumb;
            }
        }
        return null;
    }
    // These three intentionally match the APK adapter, not a generic webpage adapter.
    @Override public CharSequence getCaption(int index) { return null; }
    @Override public boolean isHardwarePlayer(int index) { return false; }
    @Override public void updateSlideshowCell(TL_iv.PageBlock block) { }
}
