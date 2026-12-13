/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (sv5).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 * Not yet integrated with the missing main menu; Android rendering remains untested.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.ImageReceiver;
import org.telegram.ui.Cells.ChatMessageCell;

final class MessageMenuAlbumView extends View {

    public final int albumWidth;

    public int originTop;

    public final ArrayList<ChatMessageCell.ChatMessageCellDelegate> originalDelegates;

    public int originLeft;

    public final Rect bubbleBounds;

    public final int[] parentLocation;

    public final int albumHeight;

    public final ArrayList<ChatMessageCell> cells;

    public final ViewGroup sourceParent;

    public ChatMessageCell touchCell;

    public final int[] hitLocation;

    public final CellLocator cellLocator;

    public class AlbumCellLocator implements CellLocator {
        public AlbumCellLocator() {
        }

        public ChatMessageCell findCell(int i) {
            ArrayList<ChatMessageCell> arrayList = MessageMenuAlbumView.this.cells;
            int size = arrayList.size();
            int i2 = 0;
            while (i2 < size) {
                Object obj = arrayList.get(i2);
                i2++;
                ChatMessageCell c2482 = (ChatMessageCell) obj;
                if (c2482.getMessageObject() != null && c2482.getMessageObject().getId() == i) {
                    return c2482;
                }
            }
            return null;
        }

        public void getCellLocation(ChatMessageCell c2482, int[] iArr) {
            MessageMenuAlbumView.this.getLocationOnScreen(iArr);
            iArr[0] = iArr[0] + (c2482.getLeft() - MessageMenuAlbumView.this.originLeft);
            iArr[1] = iArr[1] + (c2482.getTop() - MessageMenuAlbumView.this.originTop);
        }

        public View getHostView() {
            return MessageMenuAlbumView.this;
        }
    }

    public MessageMenuAlbumView(Context context, ViewGroup viewGroup, ArrayList<ChatMessageCell> arrayList) {
        super(context);
        this.parentLocation = new int[2];
        this.hitLocation = new int[2];
        this.bubbleBounds = new Rect();
        this.originalDelegates = new ArrayList<>();
        this.cellLocator = new AlbumCellLocator();
        this.sourceParent = viewGroup;
        this.cells = arrayList;
        updateOrigin();
        int size = arrayList.size();
        int iMax = 0;
        int iMax2 = 0;
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ChatMessageCell c2482 = (ChatMessageCell) obj;
            iMax = Math.max(iMax, c2482.getRight());
            iMax2 = Math.max(iMax2, c2482.getBottom());
        }
        this.albumWidth = iMax - this.originLeft;
        this.albumHeight = iMax2 - this.originTop;
    }

    public static MessageMenuAlbumView create(Context context, View view) {
        if (view instanceof ChatMessageCell) {
            ChatMessageCell c2482 = (ChatMessageCell) view;
            ViewParent parent = view.getParent();
            if (parent instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) parent;
                MessageObject.GroupedMessages currentMessagesGroup = c2482.getCurrentMessagesGroup();
                if (currentMessagesGroup != null && currentMessagesGroup.messages.size() >= 2) {
                    ArrayList<ChatMessageCell> arrayList = new ArrayList<>();
                    for (int i = 0; i < viewGroup.getChildCount(); i++) {
                        View childAt = viewGroup.getChildAt(i);
                        if (childAt instanceof ChatMessageCell) {
                            ChatMessageCell c2483 = (ChatMessageCell) childAt;
                            if (c2483.getCurrentMessagesGroup() == currentMessagesGroup && c2483.getCurrentPosition() != null) {
                                arrayList.add(c2483);
                            }
                        }
                    }
                    if (arrayList.size() != currentMessagesGroup.messages.size()) {
                        return null;
                    }
                    return new MessageMenuAlbumView(context, viewGroup, arrayList);
                }
            }
        }
        return null;
    }

    public static void drawCellLayer(Canvas canvas, ChatMessageCell c2482, int i) {
        canvas.save();
        canvas.translate(c2482.getLeft(), c2482.getTop() + c2482.getPaddingTop());
        boolean z = (c2482.getCurrentPosition().flags & 1) == 0;
        if (i == 0) {
            c2482.drawTime(canvas, 1.0f, true);
        } else if (i == 1) {
            c2482.drawNamesLayout(canvas, 1.0f);
        } else if (i != 2) {
            c2482.drawReactionsLayout(canvas, 1.0f, null);
            c2482.drawCommentLayout(canvas, 1.0f);
        } else {
            c2482.drawCaptionLayout(canvas, z, 1.0f);
        }
        canvas.restore();
    }

    public int getAlbumHeight() {
        return this.albumHeight;
    }

    @Override // android.view.View
    public void onDraw(Canvas canvas) {
        updateOrigin();
        canvas.save();
        canvas.translate(-this.originLeft, -this.originTop);
        ArrayList<ChatMessageCell> arrayList = this.cells;
        int size = arrayList.size();
        int i = 0;
        int iMin = 0;
        int iMin2 = 0;
        int iMax = 0;
        int iMax2 = 0;
        int i2 = 0;
        while (i2 < size) {
            Object obj = arrayList.get(i2);
            i2++;
            ChatMessageCell c2482 = (ChatMessageCell) obj;
            int left = c2482.getLeft() + c2482.getBackgroundDrawableLeft();
            int left2 = c2482.getLeft() + c2482.getBackgroundDrawableRight();
            int top = c2482.getTop() + c2482.getPaddingTop() + c2482.getBackgroundDrawableTop();
            int top2 = c2482.getTop() + c2482.getPaddingTop() + c2482.getBackgroundDrawableBottom();
            if ((c2482.getCurrentPosition().flags & 4) == 0) {
                top -= AndroidUtilities.dp(10.0f);
            }
            if ((c2482.getCurrentPosition().flags & 8) == 0) {
                top2 += AndroidUtilities.dp(10.0f);
            }
            iMin = iMin == 0 ? left : Math.min(iMin, left);
            iMin2 = iMin2 == 0 ? top : Math.min(iMin2, top);
            iMax = Math.max(iMax, left2);
            iMax2 = Math.max(iMax2, top2);
        }
        this.bubbleBounds.set(iMin, iMin2, iMax, iMax2);
        ChatMessageCell c2483 = (ChatMessageCell) this.cells.get(0);
        c2483.drawBackground(canvas, iMin, iMin2, iMax, iMax2, c2483.isPinnedTop(), c2483.isPinnedBottom(), false, 0);
        ArrayList<ChatMessageCell> arrayList2 = this.cells;
        int size2 = arrayList2.size();
        int i3 = 0;
        while (i3 < size2) {
            Object obj2 = arrayList2.get(i3);
            i3++;
            ChatMessageCell c2484 = (ChatMessageCell) obj2;
            canvas.save();
            canvas.translate(c2484.getLeft(), c2484.getTop());
            if (c2484.drawBackgroundInParent()) {
                canvas.save();
                canvas.translate(0.0f, c2484.starsPriceTopPadding);
                c2484.drawBackgroundInternal(canvas, true);
                canvas.restore();
            }
            c2484.draw(canvas);
            if (c2484.hasOutboundsContent()) {
                c2484.drawOutboundsContent(canvas);
            }
            canvas.restore();
        }
        ArrayList<ChatMessageCell> arrayList3 = this.cells;
        int size3 = arrayList3.size();
        int i4 = 0;
        while (i4 < size3) {
            Object obj3 = arrayList3.get(i4);
            i4++;
            ChatMessageCell c2485 = (ChatMessageCell) obj3;
            ImageReceiver avatarImage = c2485.getAvatarImage();
            if (avatarImage != null && !c2485.drawPinnedBottom()) {
                avatarImage.setImageY(Math.max(((c2485.getTop() + c2485.getPaddingTopAnimated()) + c2485.getLayoutHeight()) + c2485.getTransitionParams().deltaBottom, (c2485.getTop() + c2485.getPaddingTop()) + AndroidUtilities.dp(48.0f)) - AndroidUtilities.dp(44.0f));
                avatarImage.setAlpha(1.0f);
                avatarImage.setVisible(true, false);
                avatarImage.draw(canvas);
            }
        }
        ArrayList<ChatMessageCell> arrayList4 = this.cells;
        int size4 = arrayList4.size();
        int i5 = 0;
        while (i5 < size4) {
            Object obj4 = arrayList4.get(i5);
            i5++;
            ChatMessageCell c2486 = (ChatMessageCell) obj4;
            if (c2486.getCurrentPosition().last) {
                drawCellLayer(canvas, c2486, 0);
            }
        }
        ArrayList<ChatMessageCell> arrayList5 = this.cells;
        int size5 = arrayList5.size();
        int i6 = 0;
        while (i6 < size5) {
            Object obj5 = arrayList5.get(i6);
            i6++;
            ChatMessageCell c2487 = (ChatMessageCell) obj5;
            MessageObject.GroupedMessagePosition currentPosition = c2487.getCurrentPosition();
            if (currentPosition.minX == 0 && currentPosition.minY == 0 && c2487.isDrawNameLayout()) {
                drawCellLayer(canvas, c2487, 1);
            }
        }
        ArrayList<ChatMessageCell> arrayList6 = this.cells;
        int size6 = arrayList6.size();
        int i7 = 0;
        while (i7 < size6) {
            Object obj6 = arrayList6.get(i7);
            i7++;
            ChatMessageCell c2488 = (ChatMessageCell) obj6;
            if ((c2488.getCurrentPosition().flags & c2488.captionFlag()) != 0 && c2488.getTransitionParams().wasDraw) {
                drawCellLayer(canvas, c2488, 2);
            }
        }
        ArrayList<ChatMessageCell> arrayList7 = this.cells;
        int size7 = arrayList7.size();
        while (i < size7) {
            Object obj7 = arrayList7.get(i);
            i++;
            ChatMessageCell c2489 = (ChatMessageCell) obj7;
            int i8 = c2489.getCurrentPosition().flags;
            if ((i8 & 8) != 0 && (i8 & 1) != 0 && c2489.getTransitionParams().wasDraw) {
                drawCellLayer(canvas, c2489, 3);
            }
        }
        canvas.restore();
        postInvalidateOnAnimation();
    }

    @Override // android.view.View
    public void onMeasure(int i, int i2) {
        setMeasuredDimension(this.albumWidth, this.albumHeight);
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            this.touchCell = null;
            float x = motionEvent.getX() + this.originLeft;
            float y = motionEvent.getY() + this.originTop;
            ArrayList<ChatMessageCell> arrayList = this.cells;
            int size = arrayList.size();
            int i = 0;
            while (i < size) {
                Object obj = arrayList.get(i);
                i++;
                ChatMessageCell c2482 = (ChatMessageCell) obj;
                if (x >= c2482.getLeft() && x < c2482.getRight() && y >= c2482.getTop() && y < c2482.getBottom()) {
                    this.touchCell = c2482;
                    break;
                }
            }
        }
        ChatMessageCell c2483 = this.touchCell;
        if (c2483 == null) {
            return false;
        }
        float left = this.originLeft - c2483.getLeft();
        float top = this.originTop - c2483.getTop();
        motionEvent.offsetLocation(left, top);
        boolean zDispatchTouchEvent = c2483.dispatchTouchEvent(motionEvent);
        motionEvent.offsetLocation(-left, -top);
        if (actionMasked == 1 || actionMasked == 3) {
            this.touchCell = null;
        }
        return zDispatchTouchEvent || actionMasked != 0;
    }

    public void setCellsHidden(boolean z) {
        ArrayList<ChatMessageCell> arrayList = this.cells;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ChatMessageCell c2482 = (ChatMessageCell) obj;
            c2482.setVisibility(z ? 8 : 0);
            c2482.setAlpha(1.0f);
        }
        this.sourceParent.invalidate();
    }

    public boolean containsScreenPoint(float f, float f2) {
        if (this.bubbleBounds.isEmpty()) {
            return true;
        }
        getLocationOnScreen(this.hitLocation);
        int[] iArr = this.hitLocation;
        float f3 = (f - iArr[0]) + this.originLeft;
        float f4 = (f2 - iArr[1]) + this.originTop;
        int iM11508 = AndroidUtilities.dp(3.0f);
        Rect rect = this.bubbleBounds;
        return f3 >= ((float) (rect.left - iM11508)) && f3 <= ((float) (rect.right + iM11508)) && f4 >= ((float) (rect.top - iM11508)) && f4 <= ((float) (rect.bottom + iM11508));
    }

    public final void updateOrigin() {
        this.originLeft = Integer.MAX_VALUE;
        this.originTop = Integer.MAX_VALUE;
        ArrayList<ChatMessageCell> arrayList = this.cells;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ChatMessageCell c2482 = (ChatMessageCell) obj;
            this.originLeft = Math.min(this.originLeft, c2482.getLeft());
            this.originTop = Math.min(this.originTop, c2482.getTop());
        }
    }

    public interface CellLocator {
        ChatMessageCell findCell(int messageId);
        void getCellLocation(ChatMessageCell cell, int[] location);
        View getHostView();
    }

    public interface DelegateFactory {
        ChatMessageCell.ChatMessageCellDelegate create(ChatMessageCell cell,
                ChatMessageCell.ChatMessageCellDelegate original, CellLocator locator);
    }

    public void bindDelegates(DelegateFactory factory) {
        if (!originalDelegates.isEmpty()) return;
        for (Object object : cells) {
            ChatMessageCell cell = (ChatMessageCell) object;
            originalDelegates.add(cell.getDelegate());
            cell.setDelegate(factory.create(cell, cell.getDelegate(), cellLocator));
        }
    }

    public boolean containsCell(View view) {
        return (view instanceof ChatMessageCell) && this.cells.contains(view);
    }

    public void getSourceLocationOnScreen(int[] iArr) {
        updateOrigin();
        this.sourceParent.getLocationOnScreen(this.parentLocation);
        int[] iArr2 = this.parentLocation;
        iArr[0] = iArr2[0] + this.originLeft;
        iArr[1] = iArr2[1] + this.originTop;
    }

    public void restoreDelegates() {
        if (this.originalDelegates.size() != this.cells.size()) {
            return;
        }
        for (int i = 0; i < this.cells.size(); i++) {
            ((ChatMessageCell) this.cells.get(i)).setDelegate((ChatMessageCell.ChatMessageCellDelegate) this.originalDelegates.get(i));
        }
        this.originalDelegates.clear();
    }
}
