package uz.unnarsx.cherrygram.pillstack;

/** Index and edge behavior for the single pill stack; no UI or retained state. */
final class PillSwipeMath {
    private PillSwipeMath() {}
    static int next(int selected, int size, int direction, boolean infinite) {
        if (size < 2 || selected < 0 || selected >= size || (direction != 1 && direction != -1)) return -1;
        int next = selected + direction;
        if (!infinite && (next < 0 || next >= size)) return -1;
        return (next + size) % size;
    }
    static boolean shouldCommit(float progress, boolean released, int next) {
        return released && progress > .25f && next >= 0;
    }
    static float edgeProgress(float progress) {
        return (float) (1.0 - 1.0 / (Math.max(0, progress) * .18f + 1.0));
    }
}
