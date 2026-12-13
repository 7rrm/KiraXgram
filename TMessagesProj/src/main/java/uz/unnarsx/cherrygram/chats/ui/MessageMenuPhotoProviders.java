/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of nw5 photo providers. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import java.util.List;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.PhotoViewer;

final class MessageMenuPhotoProviders {
    private MessageMenuPhotoProviders() {}

    static final class MessageProvider extends PhotoViewer.EmptyPhotoViewerProvider {
        private final ChatMessageCell preview;
        private MessageMenuAlbumView.CellLocator locator;
        MessageProvider(ChatMessageCell preview) { this.preview = preview; }
        void setLocator(MessageMenuAlbumView.CellLocator locator) { this.locator = locator; }

        @Override public PhotoViewer.PlaceProviderObject getPlaceForPhoto(MessageObject message,
                TLRPC.FileLocation fileLocation, int index, boolean needPreview, boolean closing) {
            ChatMessageCell cell = preview;
            if (message != null && locator != null) {
                ChatMessageCell albumCell = locator.findCell(message.getId());
                if (albumCell != null) cell = albumCell;
            }
            ImageReceiver receiver = message == null || cell.getMessageObject() == null
                    || cell.getMessageObject().getId() != message.getId() ? null : cell.getPhotoImage(index);
            if (receiver == null) return null;
            int[] location = new int[2];
            if (locator != null) {
                locator.getCellLocation(cell, location);
                location[1] += cell.getPaddingTop();
            } else {
                preview.getLocationOnScreen(location);
            }
            PhotoViewer.PlaceProviderObject place = new PhotoViewer.PlaceProviderObject();
            place.viewX = location[0];
            place.viewY = location[1];
            place.parentView = locator != null ? locator.getHostView() : preview;
            place.animatingImageView = null;
            place.imageReceiver = receiver;
            if (needPreview) place.thumb = receiver.getBitmapSafe();
            place.radius = receiver.getRoundRadius(true);
            return place;
        }
    }

    static final class ArticleProvider extends PhotoViewer.EmptyPhotoViewerProvider {
        private final ChatMessageCell preview;
        private final List<TL_iv.PageBlock> blocks;
        private final int[] location = new int[2];
        ArticleProvider(ChatMessageCell preview, List<TL_iv.PageBlock> blocks) {
            this.preview = preview;
            this.blocks = blocks;
        }

        @Override public PhotoViewer.PlaceProviderObject getPlaceForPhoto(MessageObject ignored,
                TLRPC.FileLocation fileLocation, int index, boolean needPreview, boolean closing) {
            if (index < 0 || index >= blocks.size()) return null;
            MessageObject message = preview.getMessageObject();
            if (message == null || message.richLayout == null) return null;
            int[] offset = new int[2];
            ImageReceiver receiver = message.richLayout.findMediaImageReceiver(blocks.get(index), offset);
            if (receiver == null) return null;
            preview.getLocationInWindow(location);
            location[0] += preview.getTextX() + offset[0];
            location[1] += preview.getTextY() + offset[1];
            PhotoViewer.PlaceProviderObject place = new PhotoViewer.PlaceProviderObject();
            place.viewX = Math.round((float) location[0]);
            place.viewY = Math.round((float) location[1]);
            place.parentView = preview;
            place.animatingImageView = null;
            place.imageReceiver = receiver;
            if (needPreview) place.thumb = receiver.getBitmapSafe();
            place.radius = receiver.getRoundRadius(true);
            return place;
        }

        @Override public void willHidePhotoViewer() { preview.invalidate(); }
    }
}
