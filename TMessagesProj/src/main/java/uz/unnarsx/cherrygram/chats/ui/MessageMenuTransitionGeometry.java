/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of jw5.ᛛ / candidate m492. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.view.View;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.Cells.ChatMessageCell;

/** Android snapshot adapter for the main owner's transition geometry. */
final class MessageMenuTransitionGeometry {
    private MessageMenuTransitionGeometry() {}

    static boolean isDocumentGroup(ChatMessageCell cell) {
        MessageObject.GroupedMessages group = cell.getCurrentMessagesGroup();
        MessageObject message = cell.getMessageObject();
        return group != null && (group.isDocuments || message != null && (message.isMusic() || message.isDocument()));
    }

    private static MessageMenuTransitionMath.Image snapshot(ImageReceiver receiver) {
        if (receiver == null) return null;
        MessageMenuTransitionMath.Image image = new MessageMenuTransitionMath.Image();
        image.x = receiver.getImageX();
        image.y = receiver.getImageY();
        image.width = receiver.getImageWidth();
        image.height = receiver.getImageHeight();
        image.bitmapWidth = receiver.getBitmapWidth();
        image.bitmapHeight = receiver.getBitmapHeight();
        image.radii = receiver.getRoundRadius();
        return image;
    }

    private static MessageMenuTransitionMath.Cell snapshot(ChatMessageCell view) {
        MessageMenuTransitionMath.Cell cell = new MessageMenuTransitionMath.Cell();
        cell.width = view.getWidth();
        cell.height = view.getHeight();
        cell.paddingTop = view.getPaddingTop();
        cell.backgroundLeft = view.getBackgroundDrawableLeft();
        cell.backgroundRight = view.getBackgroundDrawableRight();
        cell.backgroundTop = view.getBackgroundDrawableTop();
        cell.backgroundBottom = view.getBackgroundDrawableBottom();
        cell.scale = view.getScaleX();
        cell.pivotY = view.getPivotY();
        cell.grouped = view.getCurrentMessagesGroup() != null;
        cell.documentGroup = isDocumentGroup(view);
        cell.positioned = view.getCurrentPosition() != null;
        cell.image = snapshot(view.getPhotoImage());
        return cell;
    }

    static MessageMenuTransitionMath.Result compute(View source, View target, int[] sourceLocation,
            boolean heldPress) {
        int[] parentLocation = new int[2];
        ((View) target.getParent()).getLocationOnScreen(parentLocation);
        float targetX = parentLocation[0] + target.getLeft();
        float targetY = parentLocation[1] + target.getTop();
        MessageMenuTransitionMath.Result result;
        if (target instanceof MessageMenuAlbumView) {
            int[] location = new int[2];
            ((MessageMenuAlbumView) target).getSourceLocationOnScreen(location);
            result = basic(target, location[0] - targetX, location[1] - targetY);
        } else if (source instanceof ChatMessageCell && target instanceof ChatMessageCell) {
            result = MessageMenuTransitionMath.compute(snapshot((ChatMessageCell) source),
                    snapshot((ChatMessageCell) target), sourceLocation[0], sourceLocation[1], targetX, targetY, heldPress);
        } else {
            result = basic(target, sourceLocation[0] - targetX, sourceLocation[1] - targetY);
        }
        target.setPivotX(result.pivotX);
        target.setPivotY(result.pivotY);
        return result;
    }

    private static MessageMenuTransitionMath.Result basic(View target, float dx, float dy) {
        MessageMenuTransitionMath.Result result = new MessageMenuTransitionMath.Result();
        result.dx = dx;
        result.dy = dy;
        result.right = target.getWidth();
        result.bottom = target.getHeight();
        result.pivotX = target.getWidth() / 2.0f;
        result.pivotY = target.getHeight() / 2.0f;
        return result;
    }
}
