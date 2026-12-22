package org.telegram.liquidglass.catalog;

/** Coordinate conversion for the bottom tab lens; all distances are in the bar's pixels. */
public final class BottomTabGeometry {
    private BottomTabGeometry() {}

    public static float logicalPosition(float x, float inset, float panelOffset,
                                        float tabWidth, int count, boolean ltr) {
        if (count <= 1 || tabWidth <= 0f) return 0f;
        float physical = (x - inset - panelOffset) / tabWidth - 0.5f;
        float logical = ltr ? physical : count - 1f - physical;
        return Math.max(0f, Math.min(count - 1f, logical));
    }

    public static float lensTranslation(float logical, float tabWidth, float lensWidth,
                                        float panelOffset, boolean ltr) {
        float shift = logical * tabWidth + (tabWidth - lensWidth) / 2f;
        return (ltr ? shift : -shift) + panelOffset;
    }
}
