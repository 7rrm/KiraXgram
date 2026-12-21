package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;

/** X5 header control. Its full-size view remains the touch target; its child is sized visually. */
public final class X5ChatsHeaderButton extends FrameLayout {
    private static final float DEFAULT_VISUAL_FACTOR = 1f;
    private float visualFactor = DEFAULT_VISUAL_FACTOR;
    private final BlurredBackgroundDrawable glass;
    private final Theme.ResourcesProvider resourcesProvider;
    private final TextView label;
    private final ImageView image;
    private final FrameLayout visualContent;
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean accent, destructive;

    public X5ChatsHeaderButton(Context context, BlurredBackgroundDrawableViewFactory factory,
                              BlurredBackgroundColorProvider colors, Theme.ResourcesProvider provider) {
        super(context);
        resourcesProvider = provider;
        setClipChildren(false);
        setClipToPadding(false);
        setClickable(true);
        setFocusable(true);
        visualContent = new FrameLayout(context) {
            @Override protected void dispatchDraw(Canvas canvas) {
                if (accent) {
                    float inset = AndroidUtilities.dpf2(1);
                    canvas.drawRoundRect(inset, inset, getWidth()-inset, getHeight()-inset,
                            getHeight()/2f, getHeight()/2f, tintPaint);
                }
                super.dispatchDraw(canvas);
            }
        };
        visualContent.setClipChildren(false);
        visualContent.setClipToPadding(false);
        visualContent.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        glass = factory.create(visualContent, colors).setRadius(AndroidUtilities.dp(22));
        visualContent.setBackground(glass);
        addView(visualContent, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        label = new TextView(context);
        label.setTextSize(16);
        label.setSingleLine(true);
        label.setGravity(Gravity.CENTER);
        label.setPadding(AndroidUtilities.dp(16), 0, AndroidUtilities.dp(16), 0);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        visualContent.addView(label, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        visualContent.addView(image, LayoutHelper.createFrame(26, 26, Gravity.CENTER));
        image.setVisibility(GONE);
        updateColors();
    }

    public void setText(CharSequence text) {
        image.setVisibility(GONE);
        label.setVisibility(VISIBLE);
        label.setText(text);
        setContentDescription(text);
        float visualTextWidth = label.getPaint().measureText(text.toString());
        int touchWidth = (int)Math.ceil(visualTextWidth / visualFactor) + AndroidUtilities.dp(32);
        setMinimumWidth(Math.max(AndroidUtilities.dp(44), touchWidth));
        requestLayout();
    }

    public void setIcon(int resource) {
        label.setVisibility(GONE);
        image.setVisibility(VISIBLE);
        image.setImageResource(resource);
        updateColors();
    }

    public int getDesiredWidth() { return Math.max(AndroidUtilities.dp(44), getMinimumWidth()); }
    public void setVisualFactor(float factor) {
        visualFactor = Math.max(.5f, Math.min(1f, factor));
        label.setTextSize(16 * visualFactor);
        int padding = AndroidUtilities.dp(16 * visualFactor);
        label.setPadding(padding, 0, padding, 0);
        image.setLayoutParams(LayoutHelper.createFrame(26 * visualFactor, 26 * visualFactor, Gravity.CENTER));
        if (label.getText() != null && label.getText().length() > 0) setText(label.getText());
        requestLayout();
    }
    public int getVisualInset() { return Math.max(0, (getWidth() - visualContent.getWidth()) / 2); }
    public void setAccent(boolean value) { accent = value; updateColors(); }
    public void setDestructive(boolean value) { destructive = value; updateColors(); }
    public void updateColors() {
        int color = Theme.getColor(accent ? Theme.key_chats_actionIcon : destructive ? Theme.key_text_RedRegular : Theme.key_actionBarDefaultIcon, resourcesProvider);
        label.setTextColor(color);
        image.setColorFilter(color);
        tintPaint.setColor(Theme.getColor(Theme.key_chats_actionBackground, resourcesProvider));
        tintPaint.setAlpha(165);
        glass.updateColors();
        visualContent.invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (MeasureSpec.getMode(widthSpec) == MeasureSpec.AT_MOST)
            widthSpec = MeasureSpec.makeMeasureSpec(Math.min(getDesiredWidth(), MeasureSpec.getSize(widthSpec)), MeasureSpec.EXACTLY);
        super.onMeasure(widthSpec, heightSpec);
        int visualWidth = Math.round(getMeasuredWidth() * visualFactor);
        int visualHeight = Math.round(getMeasuredHeight() * visualFactor);
        visualContent.measure(MeasureSpec.makeMeasureSpec(visualWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(visualHeight, MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int visualWidth = visualContent.getMeasuredWidth();
        int visualHeight = visualContent.getMeasuredHeight();
        visualContent.layout((getWidth() - visualWidth) / 2, (getHeight() - visualHeight) / 2,
                (getWidth() + visualWidth) / 2, (getHeight() + visualHeight) / 2);
        glass.setRadius(visualHeight / 2f);
    }

    /** Bounds of the glass surface in the header-buttons parent's coordinates, for matching glare. */
    public void getVisualBounds(RectF out) {
        float sx = getScaleX(), sy = getScaleY();
        float parentLeft = getX() + getPivotX() * (1f - sx);
        float parentTop = getY() + getPivotY() * (1f - sy);
        float left = parentLeft + visualContent.getLeft() * sx;
        float top = parentTop + visualContent.getTop() * sy;
        out.set(left, top, left + visualContent.getWidth() * sx, top + visualContent.getHeight() * sy);
    }

    public float getVisualRadius() { return visualContent.getHeight() / 2f; }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: animate().scaleX(.96f).scaleY(.96f).setDuration(100).start(); break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: animate().scaleX(1f).scaleY(1f).setDuration(160).start(); break;
        }
        return super.onTouchEvent(event);
    }
    @Override protected void onDetachedFromWindow() {
        animate().cancel(); setScaleX(1f); setScaleY(1f);
        super.onDetachedFromWindow();
    }
}
