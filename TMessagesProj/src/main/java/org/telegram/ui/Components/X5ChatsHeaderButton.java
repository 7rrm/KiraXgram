package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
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

/** X5 header control. Uses the application's existing native glass, never the donor glass library. */
public final class X5ChatsHeaderButton extends FrameLayout {
    private final BlurredBackgroundDrawable glass;
    private final Theme.ResourcesProvider resourcesProvider;
    private final TextView label;
    private final ImageView image;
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
        glass = factory.create(this, colors).setRadius(AndroidUtilities.dp(22));
        setBackground(glass);
        label = new TextView(context);
        label.setTextSize(16);
        label.setSingleLine(true);
        label.setGravity(Gravity.CENTER);
        label.setPadding(AndroidUtilities.dp(16), 0, AndroidUtilities.dp(16), 0);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(label, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(image, LayoutHelper.createFrame(26, 26, Gravity.CENTER));
        image.setVisibility(GONE);
        updateColors();
    }

    public void setText(CharSequence text) {
        image.setVisibility(GONE);
        label.setVisibility(VISIBLE);
        label.setText(text);
        setContentDescription(text);
        setMinimumWidth(Math.max(AndroidUtilities.dp(44), (int)Math.ceil(label.getPaint().measureText(text.toString())) + AndroidUtilities.dp(32)));
        requestLayout();
    }

    public void setIcon(int resource) {
        label.setVisibility(GONE);
        image.setVisibility(VISIBLE);
        image.setImageResource(resource);
        updateColors();
    }

    public int getDesiredWidth() { return Math.max(AndroidUtilities.dp(44), getMinimumWidth()); }
    public void setAccent(boolean value) { accent = value; updateColors(); }
    public void setDestructive(boolean value) { destructive = value; updateColors(); }
    public void updateColors() {
        int color = Theme.getColor(accent ? Theme.key_chats_actionIcon : destructive ? Theme.key_text_RedRegular : Theme.key_actionBarDefaultIcon, resourcesProvider);
        label.setTextColor(color);
        image.setColorFilter(color);
        tintPaint.setColor(Theme.getColor(Theme.key_chats_actionBackground, resourcesProvider));
        tintPaint.setAlpha(165);
        glass.updateColors();
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (MeasureSpec.getMode(widthSpec) == MeasureSpec.AT_MOST)
            widthSpec = MeasureSpec.makeMeasureSpec(Math.min(getDesiredWidth(), MeasureSpec.getSize(widthSpec)), MeasureSpec.EXACTLY);
        super.onMeasure(widthSpec, heightSpec);
    }
    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        glass.setRadius(h / 2f);
    }
    @Override protected void dispatchDraw(Canvas canvas) {
        if (accent) {
            float inset = AndroidUtilities.dpf2(1);
            canvas.drawRoundRect(inset, inset, getWidth()-inset, getHeight()-inset, getHeight()/2f, getHeight()/2f, tintPaint);
        }
        super.dispatchDraw(canvas);
    }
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
