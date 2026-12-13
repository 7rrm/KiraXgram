/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.preferences.tabs;

import android.content.ClipData;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.DragEvent;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.List;
import org.telegram.messenger.AndroidUtilities;
import androidx.core.graphics.ColorUtils;
import me.vkryl.android.animator.FactorAnimator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.glass.GlassTabView;
import uz.unnarsx.cherrygram.core.ui.mainTabs.MainTabsManager;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import org.telegram.ui.ActionBar.Theme;

/** Recovered APK bu4, including drag reorder and tab enable/disable persistence. */
public class MainTabsPreviewCell extends ViewGroup implements FactorAnimator.Target {

    public int[] f127;

    public int[] f128;

    public Theme.ResourcesProvider f129;

    public float[] f130;

    public View f131;

    public List<MainTabsManager.Tab> f132;

    public int f133;

    public boolean f134;

    public int[] f135;

    public Runnable f136;

    public float[] f137;

    public GlassTabView[] f138;

    public Context f139;

    public int f140;

    public int f141;

    public MainTabsPreviewCell(Context context) {
        super(context);
    }

    @Override // android.view.View
    public boolean onDragEvent(DragEvent dragEvent) {
        View view;
        int action = dragEvent.getAction();
        if (action == 1) {
            View view2 = this.f131;
            if (view2 != null) {
                view2.setVisibility(4);
            }
            return true;
        }
        if (action != 3) {
            if (action == 4 && (view = this.f131) != null) {
                view.setVisibility(0);
                this.f131 = null;
            }
            return true;
        }
        int i = Integer.parseInt(dragEvent.getClipData().getItemAt(0).getText().toString());
        int iM62 = m62(dragEvent.getX());
        if (i != iM62) {
            m65(i, iM62);
        }
        return true;
    }

    @Override // android.view.ViewGroup, android.view.View
    public void onLayout(boolean z, int i, int i2, int i3, int i4) {
        int childCount = getChildCount();
        for (int i5 = 0; i5 < childCount; i5++) {
            View childAt = getChildAt(i5);
            int paddingTop = getPaddingTop();
            int paddingLeft = getPaddingLeft() + this.f135[i5];
            childAt.layout(paddingLeft, paddingTop, childAt.getMeasuredWidth() + paddingLeft, childAt.getMeasuredHeight() + paddingTop);
        }
    }

    @Override // android.view.View
    public void onMeasure(int i, int i2) {
        float f;
        int size = View.MeasureSpec.getSize(i);
        int size2 = View.MeasureSpec.getSize(i2);
        if (getChildCount() == 0) {
            setMeasuredDimension(size, size2);
            return;
        }
        int paddingTop = (size2 - getPaddingTop()) - getPaddingBottom();
        int i3 = AndroidUtilities.dp(CherrygramAppearanceConfig.INSTANCE.getShowMainTabsTitle() ? 24.0f : 12.0f);
        m67();
        if (this.f133 <= 0) {
            setMeasuredDimension(size, size2);
            return;
        }
        int i4 = 0;
        int iMax = (Math.max(size, this.f134 ? 0 : getResources().getDisplayMetrics().widthPixels - AndroidUtilities.dp(10.0f)) - getPaddingLeft()) - getPaddingRight();
        int iMin = Math.min(AndroidUtilities.dp(320.0f) / 2, iMax);
        float f2 = 16.0f;
        int i5 = (iMax / this.f133) - (AndroidUtilities.dp(16.0f) << 1);
        int childCount = getChildCount();
        int i6 = 0;
        int i7 = 0;
        float f3 = 0.0f;
        while (i6 < childCount) {
            if (getChildAt(i6).getVisibility() != 0) {
                float[] fArr = this.f137;
                f = f2;
                this.f130[i6] = 0.0f;
                fArr[i6] = 0.0f;
                this.f128[i6] = i4;
            } else {
                f = f2;
                float fMax = Math.max(this.f137[i6], (AndroidUtilities.dp(12.0f) << 1) + i3);
                float f4 = i5;
                float[] fArr2 = this.f130;
                if (fMax > f4) {
                    fArr2[i6] = fMax + (AndroidUtilities.dp(13.0f) << 1);
                } else {
                    fArr2[i6] = fMax + (AndroidUtilities.dp(f) << 1);
                }
                this.f128[i6] = 1;
                f3 += this.f130[i6];
                i7++;
            }
            i6++;
            f2 = f;
            i4 = 0;
        }
        if (i7 == 0) {
            int childCount2 = getChildCount();
            for (int i8 = 0; i8 < childCount2; i8++) {
                this.f128[i8] = getChildAt(i8).getVisibility() != 8 ? 1 : 0;
            }
            int i9 = this.f133;
            i7 = i9 > 0 ? i9 : 1;
        }
        float f5 = iMax;
        if (f3 > f5) {
            float f6 = f5 / f3;
            int childCount3 = getChildCount();
            for (int i10 = 0; i10 < childCount3; i10++) {
                float[] fArr3 = this.f130;
                fArr3[i10] = fArr3[i10] * f6;
            }
        } else {
            float fMin = iMin;
            if (f3 < fMin) {
                if (this.f133 == 1) {
                    fMin = Math.min(i3 + f3, f5 * 0.5f);
                }
                float f7 = i7 > 0 ? (fMin - f3) / i7 : 0.0f;
                int childCount4 = getChildCount();
                for (int i11 = 0; i11 < childCount4; i11++) {
                    float[] fArr4 = this.f130;
                    fArr4[i11] = fArr4[i11] + (this.f128[i11] * f7);
                }
            }
        }
        int childCount5 = getChildCount();
        int i12 = 0;
        for (int i13 = 0; i13 < childCount5; i13++) {
            this.f127[i13] = Math.round(this.f130[i13]);
            this.f135[i13] = i12;
            i12 += this.f127[i13];
        }
        setMeasuredDimension(i12 + getPaddingLeft() + getPaddingRight(), size2);
        int childCount6 = getChildCount();
        for (int i14 = 0; i14 < childCount6; i14++) {
            getChildAt(i14).measure(View.MeasureSpec.makeMeasureSpec(this.f127[i14], 1073741824), View.MeasureSpec.makeMeasureSpec(paddingTop, 1073741824));
        }
    }

    public void setEditMode(boolean z) {
        this.f134 = z;
    }

    public void setOnTabsChangedListener(Runnable runnable) {
        this.f136 = runnable;
    }

    public final void m59() {
        MainTabsManager.INSTANCE.saveTabs(this.f132);
        Runnable runnable = this.f136;
        if (runnable != null) {
            runnable.run();
        }
    }

    public final void m60(int i) {
        View childAt = getChildAt(i);
        if (childAt == null) {
            return;
        }
        this.f131 = childAt;
        childAt.startDragAndDrop(ClipData.newPlainText("index", String.valueOf(i)), new View.DragShadowBuilder(childAt), null, 0);
    }

    public final int m62(float f) {
        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View childAt = getChildAt(i);
            if (((MainTabsManager.Tab) this.f132.get(i)).getType() == MainTabsManager.TabType.SEARCH || f < childAt.getRight()) {
                return i;
            }
        }
        return childCount - 1;
    }

    public final /* synthetic */ boolean m63(MainTabsManager.Tab c0311, int i, View view) {
        if (c0311.getType() == MainTabsManager.TabType.SEARCH) {
            return false;
        }
        m60(i);
        return true;
    }

    public final /* synthetic */ void m64(MainTabsManager.Tab c0311, GlassTabView GlassTabViewVar, View view) {
        if (c0311.getType() == MainTabsManager.TabType.CHATS) {
            return;
        }
        if (c0311.getType() == MainTabsManager.TabType.SEARCH) {
            CherrygramAppearanceConfig c0605 = CherrygramAppearanceConfig.INSTANCE;
            c0605.setShowSearchInTabs(!c0605.getShowSearchInTabs());
        }
        boolean z = !c0311.enabled;
        c0311.enabled = z;
        GlassTabViewVar.setEnabledVisual(z);
        m59();
    }

    public final void m65(int i, int i2) {
        List list = this.f132;
        if (list == null || i == i2) {
            return;
        }
        if (i2 >= list.size()) {
            i2 = this.f132.size() - 1;
        }
        if (((MainTabsManager.Tab) this.f132.get(i2)).getType() == MainTabsManager.TabType.SEARCH) {
            i2--;
        }
        this.f132.add(i2, (MainTabsManager.Tab) this.f132.remove(i));
        m59();
        setTabs(this.f132, this.f139, this.f129, this.f141, true, true);
    }

    public void setTabs(List<MainTabsManager.Tab> list, Context context, Theme.ResourcesProvider r13, int i, boolean z, boolean z2) {
        this.f132 = list;
        this.f139 = context;
        this.f129 = r13;
        this.f141 = i;
        removeAllViews();
        ArrayList arrayList = new ArrayList(list);
        this.f138 = new GlassTabView[arrayList.size()];
        for (int index = 0; index < arrayList.size(); index++) {
            final int i2 = index;
            final MainTabsManager.Tab c0311 = (MainTabsManager.Tab) arrayList.get(i2);
            final GlassTabView GlassTabViewVarM3248 = MainTabsManager.INSTANCE.createTabView(context, r13, i, c0311.getType(), z, z2);
            if (c0311.getType() == MainTabsManager.TabType.SEARCH && z && i2 > 0) {
                GlassTabViewVarM3248.setBackground(new C0004(this, ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_switchTrack, r13), 63)));
                GlassTabViewVarM3248.setPadding(0, 0, 0, 0);
            }
            GlassTabViewVarM3248.setEnabledVisual(c0311.enabled);
            GlassTabViewVarM3248.setOnClickListener(new View.OnClickListener() { // from class: zt4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainTabsPreviewCell.this.m64(c0311, GlassTabViewVarM3248, view);
                }
            });
            GlassTabViewVarM3248.setOnLongClickListener(new View.OnLongClickListener() { // from class: au4
                @Override // android.view.View.OnLongClickListener
                public final boolean onLongClick(View view) {
                    return MainTabsPreviewCell.this.m63(c0311, i2, view);
                }
            });
            this.f138[i2] = GlassTabViewVarM3248;
            addView((View) GlassTabViewVarM3248, (ViewGroup.LayoutParams) LayoutHelper.createLinear(0, -1, 1.0f));
        }
    }

    public final void m67() {
        int childCount = getChildCount();
        float[] fArr = this.f137;
        if (fArr == null || fArr.length < childCount) {
            this.f137 = new float[childCount];
            this.f130 = new float[childCount];
            this.f128 = new int[childCount];
            this.f135 = new int[childCount];
            this.f127 = new int[childCount];
        }
        int i = 0;
        float fMax = 0.0f;
        for (int i2 = 0; i2 < childCount; i2++) {
            int visibility = getChildAt(i2).getVisibility();
            float[] fArr2 = this.f137;
            if (visibility == 8) {
                fArr2[i2] = -1.0f;
            } else {
                fArr2[i2] = 0.0f;
                fMax = Math.max(fMax, 0.0f);
                i++;
            }
        }
        this.f140 = (int) Math.ceil(fMax);
        this.f133 = i;
    }

    public class C0004 extends Drawable {

        public final /* synthetic */ int f142;

        public final /* synthetic */ MainTabsPreviewCell f143;

        public final Paint f144 = new Paint(1);

        public C0004(MainTabsPreviewCell MainTabsPreviewCellVar, int i) {
            this.f142 = i;
            this.f143 = MainTabsPreviewCellVar;
        }

        @Override // android.graphics.drawable.Drawable
        public void draw(Canvas canvas) {
            this.f144.setColor(this.f142);
            float f = AndroidUtilities.dp(2.0f);
            this.f144.setStrokeWidth(f);
            this.f144.setStrokeCap(Paint.Cap.ROUND);
            float f2 = AndroidUtilities.dp(6.0f);
            float f3 = f / 2.0f;
            canvas.drawLine(f3, f2, f3, getBounds().height() - f2, this.f144);
        }

        @Override // android.graphics.drawable.Drawable
        public int getOpacity() {
            return -3;
        }

        @Override // android.graphics.drawable.Drawable
        public void setAlpha(int i) {
        }

        @Override // android.graphics.drawable.Drawable
        public void setColorFilter(ColorFilter colorFilter) {
        }
    }

    public void onFactorChanged(int i, float f, float f2, FactorAnimator FactorAnimatorVar) {
    }
}
