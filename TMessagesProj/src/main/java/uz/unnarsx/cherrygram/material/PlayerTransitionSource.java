package uz.unnarsx.cherrygram.material;
/** Optional source geometry for full-player transitions; no player UI is instantiated here. */
public interface PlayerTransitionSource {
    boolean canTransition();
    void getCardRect(android.graphics.RectF out);
    void getCoverRect(android.graphics.RectF out);
    float getCardRadius();
    float getCoverRadius();
    int getCardColor();
    android.graphics.Bitmap captureCard();
    android.graphics.Bitmap getCoverBitmap();
    void setTransitionHidden(boolean hidden);
}
