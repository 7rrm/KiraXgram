package uz.unnarsx.cherrygram.saved;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.BackgroundGradientDrawable;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

import com.radolyn.ayugram.AyuConfig;

/**
 * Live preview of a "deleted" message with the current deleted-messages
 * styling, ported from AyuGram's DeletedMessagePreviewCell (uses a real
 * ChatMessageCell with a fake message, like ThemePreviewMessagesCell).
 */
public class SavedPreviewView extends FrameLayout {

    private final BaseFragment fragment;
    private final int currentAccount;
    private final INavigationLayout parentLayout;

    private ChatMessageCell cell;
    private MessageObject messageObject;
    private Drawable wallpaperDrawable;
    private ValueAnimator semiTransparencyAnimator;

    private boolean semiTransparent;

    public SavedPreviewView(@NonNull Context context, BaseFragment fragment) {
        super(context);
        this.fragment = fragment;
        currentAccount = UserConfig.selectedAccount;
        parentLayout = fragment.getParentLayout();

        setWillNotDraw(false);

        semiTransparent = AyuConfig.getSemiTransparentDeletedMessages();

        TLRPC.Message message = new TLRPC.TL_message();
        message.message = LocaleController.getString(R.string.X5SavedPreviewText);
        message.date = (int) (System.currentTimeMillis() / 1000) - 60 * 60 + 60;
        message.dialog_id = 1;
        message.flags = 259;
        message.from_id = new TLRPC.TL_peerUser();
        message.from_id.user_id = UserConfig.getInstance(currentAccount).getClientUserId();
        message.id = 1;
        message.out = false;
        message.peer_id = new TLRPC.TL_peerUser();
        message.peer_id.user_id = 0;
        message.media = new TLRPC.TL_messageMediaEmpty();
        message.ayuDeleted = true;

        messageObject = new MessageObject(currentAccount, message, true, false);
        messageObject.forceAvatar = true;
        messageObject.eventId = 1;

        cell = new ChatMessageCell(context, currentAccount, false, null, null);
        cell.isChat = true;
        cell.setFullyDraw(true);
        cell.setDelegate(new ChatMessageCell.ChatMessageCellDelegate() {
            @Override
            public boolean canPerformActions() {
                return true;
            }

            @Override
            public boolean isProgressLoading(ChatMessageCell cell, int type) {
                return false;
            }
        });
        cell.setMessageObject(messageObject, null, false, false, false);
        cell.setForceSemiTransparent(semiTransparent ? 3 : 4);
        addView(cell, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        Drawable backgroundDrawable = ContextCompat.getDrawable(context, R.drawable.greydivider_bottom);
        backgroundDrawable.setTint(Theme.getColor(Theme.key_windowBackgroundGrayShadow));
        setForeground(backgroundDrawable);
        invalidateTime();
    }

    private void invalidateTime() {
        messageObject.messageOwner.ayuDeleted = false;
        cell.setMessageObject(messageObject, null, false, false, false);
        cell.invalidate();
        messageObject.messageOwner.ayuDeleted = true;
        cell.setMessageObject(messageObject, null, false, false, false);
        cell.invalidate();
    }

    public void refresh() {
        semiTransparent = AyuConfig.getSemiTransparentDeletedMessages();
        if (cell != null) {
            cell.setForceSemiTransparent(semiTransparent ? 3 : 4);
        }
        invalidateTime();
    }

    public void setSemiTransparent(boolean semiTransparent) {
        if (this.semiTransparent == semiTransparent) {
            return;
        }
        this.semiTransparent = semiTransparent;
        invalidateTime();
    }

    private float getAyuAlpha() {
        return semiTransparent ? 0.7f : 1.0f;
    }

    private void animateSemiTransparency() {
        if (semiTransparencyAnimator != null) {
            semiTransparencyAnimator.cancel();
        }
        cell.setForceSemiTransparent(semiTransparent ? 1 : 2);
        semiTransparencyAnimator = ValueAnimator.ofFloat(0f, 1f);
        semiTransparencyAnimator.setDuration(220);
        semiTransparencyAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        final boolean[] flipped = {false};
        semiTransparencyAnimator.addUpdateListener(animation -> {
            float t = (Float) animation.getAnimatedValue();
            if (t > 0.5f && !flipped[0]) {
                flipped[0] = true;
                cell.setForceSemiTransparent(semiTransparent ? 2 : 1);
            }
        });
        semiTransparencyAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (semiTransparencyAnimator == animation) {
                    semiTransparencyAnimator = null;
                }
                cell.setForceSemiTransparent(semiTransparent ? 3 : 4);
                cell.setMessageObject(messageObject, null, false, false, false);
                cell.invalidate();
            }
        });
        semiTransparencyAnimator.start();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if (getHeight() > 0 && cell.getHeight() > 0) {
                cell.setTranslationY((getHeight() - cell.getHeight()) / 2f);
            }
        });
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (wallpaperDrawable == null) {
            wallpaperDrawable = Theme.getCachedWallpaperNonBlocking();
        }
        Drawable drawable = wallpaperDrawable;
        if (drawable == null) {
            canvas.drawColor(Theme.getColor(Theme.key_windowBackgroundGray));
            return;
        }
        if (drawable instanceof BackgroundGradientDrawable) {
            ((BackgroundGradientDrawable) drawable).drawExactBoundsSize(canvas, this);
        } else if (drawable instanceof ColorDrawable || drawable instanceof GradientDrawable || drawable instanceof MotionBackgroundDrawable) {
            drawable.setBounds(0, 0, getWidth(), getHeight());
            drawable.draw(canvas);
        } else if (drawable instanceof BitmapDrawable && drawable.getIntrinsicWidth() > 0 && drawable.getIntrinsicHeight() > 0) {
            int viewWidth = getWidth();
            int viewHeight = getHeight();
            float scaleX = (float) viewWidth / drawable.getIntrinsicWidth();
            float scaleY = (float) viewHeight / drawable.getIntrinsicHeight();
            float scale = Math.max(scaleX, scaleY);
            int width = (int) Math.ceil(drawable.getIntrinsicWidth() * scale);
            int height = (int) Math.ceil(drawable.getIntrinsicHeight() * scale);
            int x = (viewWidth - width) / 2;
            int y = (viewHeight - height) / 2;
            drawable.setBounds(x, y, x + width, y + height);
            drawable.draw(canvas);
        } else {
            drawable.setBounds(0, 0, getWidth(), getHeight());
            drawable.draw(canvas);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (semiTransparencyAnimator != null) {
            semiTransparencyAnimator.cancel();
            semiTransparencyAnimator = null;
        }
    }
}
