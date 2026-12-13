/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram adaptation of nw5 clone state and assembly. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Path;
import android.view.View;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongUnaryOperator;
import java.util.function.Predicate;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;

/** Concrete nw5 clone owner. Main popup geometry and lifecycle still belong to MessageMenuHelper. */
final class MessageMenuCloneOwner implements MessageMenuCloneCell.Host {
    private final ChatActivity chat;
    private final BooleanSupplier selectionEnabled;
    private final Consumer<Runnable> runAfterMenuClosed;
    private final MessageMenuCellRefresher refresher;
    private final ArrayList<MessageMenuDelegateBridge> delegates = new ArrayList<>();
    private MessageMenuSelectionController selection;
    private MessageMenuVideoHandoff video;
    private Runnable cancelTouch;
    private Path clipPath;
    private boolean clippingDisabled;
    private boolean albumClipped;
    private float revealProgress = 1.0f;
    private float avatarAlpha = 1.0f;
    private float avatarClipProgress;
    private float avatarClipBottom = Float.NaN;
    private float clipTop = Float.NaN;
    private float clipBottom = Float.NaN;

    MessageMenuCloneOwner(ChatActivity chat, BooleanSupplier selectionEnabled,
            Consumer<Runnable> runAfterMenuClosed, LongUnaryOperator animationDuration,
            Predicate<MessageObject> hasTemporaryCaption) {
        this.chat = chat;
        this.selectionEnabled = selectionEnabled;
        this.runAfterMenuClosed = runAfterMenuClosed;
        refresher = new MessageMenuCellRefresher(chat, animationDuration, hasTemporaryCaption);
    }

    MessageMenuDelegateBridge createDelegate(MessageObject message, ChatMessageCell preview) {
        MessageMenuDelegateBridge delegate = new MessageMenuDelegateBridge(chat, message, preview, runAfterMenuClosed) {
            @Override protected void refreshCell(ChatMessageCell cell, boolean updateChatRow) {
                refresher.refresh(cell, updateChatRow);
            }
        };
        delegate.setSelectionHelper(selection == null ? null : selection.getHelper());
        delegate.setVideoHandoff(video);
        delegates.add(delegate);
        return delegate;
    }

    MessageMenuCloneCell createClone(MessageObject message, View source,
            boolean nonCellIsChat, boolean retainDocumentGroup) {
        return MessageMenuCloneFactory.create(this,
                (activity, selected, preview) -> createDelegate(selected, preview), chat, message,
                source, nonCellIsChat, retainDocumentGroup);
    }

    void bindAlbum(MessageMenuAlbumView album) {
        album.bindDelegates((cell, original, locator) -> {
            MessageMenuDelegateBridge delegate = createDelegate(cell.getMessageObject(), cell);
            delegate.setOriginalDelegate(original);
            delegate.setCellLocator(locator);
            return delegate;
        });
    }

    void setSelection(MessageMenuSelectionController selection) {
        this.selection = selection;
        for (MessageMenuDelegateBridge delegate : delegates)
            delegate.setSelectionHelper(selection == null ? null : selection.getHelper());
    }

    void setVideo(MessageMenuVideoHandoff video) {
        this.video = video;
        for (MessageMenuDelegateBridge delegate : delegates) delegate.setVideoHandoff(video);
    }

    void updateVisiblePart(ScrollView scroll, ChatMessageCell cell) { refresher.updateVisiblePart(scroll, cell); }
    void cancelTouch() { if (cancelTouch != null) cancelTouch.run(); }

    void setClipState(Path path, boolean disabled, boolean album, float top, float bottom, float progress) {
        clipPath = path;
        clippingDisabled = disabled;
        albumClipped = album;
        clipTop = top;
        clipBottom = bottom;
        revealProgress = progress;
    }

    void setAvatarState(float alpha, float bottom, float progress) {
        avatarAlpha = alpha;
        avatarClipBottom = bottom;
        avatarClipProgress = progress;
    }

    @Override public void setCancelTouch(Runnable runnable) { cancelTouch = runnable; }
    @Override public MessageMenuSelectionController getSelectionController() { return selection; }
    @Override public boolean isSelectionEnabled() { return selectionEnabled.getAsBoolean(); }
    @Override public boolean isClippingDisabled() { return clippingDisabled; }
    @Override public boolean isAlbumClipped() { return albumClipped; }
    @Override public float getAvatarAlpha() { return avatarAlpha; }
    @Override public float getAvatarClipBottom() { return avatarClipBottom; }
    @Override public float getAvatarClipProgress() { return avatarClipProgress; }
    @Override public Path getClipPath() { return clipPath; }
    @Override public float getRevealProgress() { return revealProgress; }
    @Override public float getClipTop() { return clipTop; }
    @Override public float getClipBottom() { return clipBottom; }
    @Override public void refreshCell(ChatMessageCell cell) { refresher.refresh(cell, false); }
}
