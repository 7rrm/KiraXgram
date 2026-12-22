package org.telegram.liquidglass.catalog;

public final class BottomTabGeometryTest {
    private static void near(float expected, float actual) {
        if (Math.abs(expected - actual) > 0.0001f) {
            throw new AssertionError("expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        float inset = 4f;
        for (boolean ltr : new boolean[] {true, false}) {
            for (int count = 1; count <= 8; count++) {
                for (float tabWidth : new float[] {38f, 57.5f, 90f}) {
                    for (float panelOffset : new float[] {-3f, 0f, 3f}) {
                        float innerWidth = tabWidth * count;
                        for (int index = 0; index < count; index++) {
                            float physical = ltr ? index : count - 1 - index;
                            float x = inset + panelOffset + (physical + 0.5f) * tabWidth;
                            near(index, BottomTabGeometry.logicalPosition(x, inset, panelOffset, tabWidth, count, ltr));
                            for (float lensWidth : new float[] {tabWidth, 48f, tabWidth * .75f}) {
                                float baseLeft = ltr ? inset : inset + innerWidth - lensWidth;
                                float center = baseLeft + BottomTabGeometry.lensTranslation(index, tabWidth, lensWidth, panelOffset, ltr) + lensWidth / 2f;
                                near(x, center);
                            }
                            if (count > 1 && physical < count - 1) {
                                float right = BottomTabGeometry.logicalPosition(x + tabWidth / 4f, inset, panelOffset, tabWidth, count, ltr);
                                near(index + (ltr ? .25f : -.25f), right);
                            }
                            if (count > 1 && physical > 0) {
                                float left = BottomTabGeometry.logicalPosition(x - tabWidth / 4f, inset, panelOffset, tabWidth, count, ltr);
                                near(index + (ltr ? -.25f : .25f), left);
                            }
                        }
                        near(ltr ? 0 : count - 1, BottomTabGeometry.logicalPosition(-1000f, inset, panelOffset, tabWidth, count, ltr));
                        near(ltr ? count - 1 : 0, BottomTabGeometry.logicalPosition(10000f, inset, panelOffset, tabWidth, count, ltr));
                    }
                }
            }
        }
        near(0, BottomTabGeometry.logicalPosition(10, 4, 0, 0, 3, true));
        System.out.println("BottomTabGeometryTest passed");
    }
}
