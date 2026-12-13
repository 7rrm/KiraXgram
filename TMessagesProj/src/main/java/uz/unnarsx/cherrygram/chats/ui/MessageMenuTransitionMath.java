/* Cherrygram / KiraXgram. GPL v3 or later. See LICENSE and APK_RECOVERY.md. */
package uz.unnarsx.cherrygram.chats.ui;

/** Main jw5 transition geometry, independent of Android so all branches can be tested. */
final class MessageMenuTransitionMath {
    static final class Image {
        float x, y, width, height, bitmapWidth, bitmapHeight;
        int[] radii;
        float centerX() { return x + width / 2.0f; }
        float centerY() { return y + height / 2.0f; }
    }
    static final class Cell {
        float width, height, paddingTop, backgroundLeft, backgroundTop, backgroundRight, backgroundBottom;
        float scale = 1.0f, pivotY;
        boolean grouped, documentGroup, positioned;
        Image image;
    }
    static final class Result {
        float dx, dy, pivotX, pivotY, scale = 1.0f;
        float left, top, right, bottom;
        boolean clip;
        final float[] radii = new float[4];
    }
    private MessageMenuTransitionMath() {}

    static Result compute(Cell source, Cell target, float sourceX, float sourceY,
            float targetX, float targetY, boolean heldPress) {
        Result result = new Result();
        result.dx = sourceX - targetX;
        result.dy = sourceY - targetY;
        result.pivotX = target.width / 2.0f;
        result.pivotY = target.height / 2.0f;
        result.right = target.width;
        result.bottom = target.height;
        Image from = source.image, to = target.image;
        boolean hasImages = from != null && to != null && from.width > 0.0f && to.width > 0.0f;
        if (source.documentGroup && target.positioned) {
            result.dx = sourceX + source.backgroundLeft - targetX - target.backgroundLeft;
            result.dy = sourceY + source.paddingTop + source.backgroundTop
                    - targetY - target.paddingTop - target.backgroundTop;
        } else if (!source.grouped || source.documentGroup || !hasImages) {
            if (heldPress) {
                result.scale = source.scale;
                result.pivotX = (target.backgroundLeft + target.backgroundRight) / 2.0f;
                result.pivotY = target.paddingTop + target.backgroundBottom;
                float sourceBottom = source.paddingTop + source.backgroundBottom;
                result.dx = sourceX + (source.backgroundLeft + source.backgroundRight) / 2.0f - targetX - result.pivotX;
                result.dy = sourceY + source.pivotY + (sourceBottom - source.pivotY) * source.scale
                        - targetY - result.pivotY;
            } else {
                result.pivotY = target.backgroundBottom;
                result.dy = sourceY + source.backgroundBottom - targetY - target.backgroundBottom;
            }
        } else {
            float bitmapWidth = to.bitmapWidth, bitmapHeight = to.bitmapHeight;
            if (bitmapWidth <= 0.0f || bitmapHeight <= 0.0f) {
                bitmapWidth = from.bitmapWidth;
                bitmapHeight = from.bitmapHeight;
            }
            if (bitmapWidth > 0.0f && bitmapHeight > 0.0f && to.height > 0.0f && from.height > 0.0f) {
                result.scale = Math.max(from.width / bitmapWidth, from.height / bitmapHeight)
                        / Math.max(to.width / bitmapWidth, to.height / bitmapHeight);
            } else if (to.height > 0.0f && from.height > 0.0f) {
                result.scale = Math.max(from.width / to.width, from.height / to.height);
            } else {
                result.scale = from.width / to.width;
            }
            result.scale = Math.max(0.05f, Math.min(4.0f, result.scale));
            result.pivotX = to.centerX();
            result.pivotY = to.centerY();
            float halfWidth = from.width / result.scale / 2.0f;
            float halfHeight = from.height / result.scale / 2.0f;
            result.left = Math.max(result.pivotX - halfWidth, to.x);
            result.top = Math.max(result.pivotY - halfHeight, to.y);
            result.right = Math.min(result.pivotX + halfWidth, to.x + to.width);
            result.bottom = Math.min(result.pivotY + halfHeight, to.y + to.height);
            result.clip = true;
            if (from.radii != null) {
                for (int i = 0; i < 4 && i < from.radii.length; i++) result.radii[i] = from.radii[i] / result.scale;
            }
            result.dx = sourceX + from.centerX() - targetX - to.centerX();
            result.dy = sourceY + from.centerY() - targetY - to.centerY();
        }
        result.left = Math.max(0.0f, result.left);
        result.top = Math.max(0.0f, result.top);
        result.right = Math.min(target.width, result.right);
        result.bottom = Math.min(target.height, result.bottom);
        result.clip = result.clip || result.left > 0 || result.top > 0
                || result.right < target.width || result.bottom < target.height;
        return result;
    }

    static float clamp(float value) { return Math.max(0.0f, Math.min(1.0f, value)); }
    static float smooth(float value) { float t = clamp(value); return t * t * (3.0f - 2.0f * t); }
    static float lerp(float start, float end, float t) { return start + (end - start) * t; }
}
