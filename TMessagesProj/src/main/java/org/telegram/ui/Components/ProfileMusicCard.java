package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.messenger.utils.ViewOutlineProviderImpl;

public class ProfileMusicCard extends FrameLayout implements NotificationCenter.NotificationCenterDelegate {

    private static final long MUSIC_EMOJI_ID = 5271627010681108586L;

    private static final float[] PATTERN = {
        -5.5f, 20f, 20f, 0.35f,
        -5.5f, -20f, 20f, 0.35f,
        -36f, -42f, 22f, 0.375f,
        -36f, 0f, 25f, 0.425f,
        -36f, 42f, 22f, 0.375f,
        -70f, 22f, 23f, 0.35f,
        -70f, -22f, 23f, 0.35f,
        -99f, 46f, 21f, 0.275f,
        -99f, 0f, 22f, 0.325f,
        -99f, -46f, 21f, 0.275f,
        -128f, -23f, 20f, 0.225f,
        -128f, 23f, 20f, 0.225f
    };

    private final Theme.ResourcesProvider resourcesProvider;
    private final FrameLayout cardLayout;
    private final BackupImageView imageView;
    private final TextView nameView;
    private final TextView artistView;
    private final AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable emoji;
    private final GradientDrawable background;

    private boolean hasCover;
    private int accentColor;
    private int bubbleColor;
    private long currentEmojiId = -1;
    private long currentDocumentId = -1;
    private Runnable onCardClick;

    private int currentAccount;
    private boolean playingDim;

    public ProfileMusicCard(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setPadding(dp(12), 0, dp(12), 0);

        background = new GradientDrawable() {
            @Override
            protected void onBoundsChange(Rect bounds) {
                super.onBoundsChange(bounds);
                setGradientRadius(bounds.width() * 2f);
            }
        };
        background.setDither(true);
        background.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        background.setGradientCenter(1f, 0.5f);
        background.setCornerRadius(dpf2(20));

        cardLayout = new FrameLayout(context) {
            @Override
            protected void dispatchDraw(@NonNull Canvas canvas) {
                emoji.setColor(accentColor);
                drawPattern(canvas, emoji, getWidth(), getHeight(), hasCover ? 1f : 0.4f);
                super.dispatchDraw(canvas);
            }
        };
        cardLayout.setBackground(background);
        cardLayout.setClipToOutline(true);
        cardLayout.setOutlineProvider(ViewOutlineProviderImpl.fromDrawable(background));
        cardLayout.setClickable(true);
        cardLayout.setOnClickListener(v -> {
            if (onCardClick != null) {
                onCardClick.run();
            }
        });
        ScaleStateListAnimator.apply(cardLayout, 0.035f, 1.5f);
        addView(cardLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        emoji = new AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable(cardLayout, false, dp(20), AnimatedEmojiDrawable.CACHE_TYPE_ALERT_PREVIEW_STATIC);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        cardLayout.addView(row, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 12, 12, 12, 12));

        imageView = new BackupImageView(context);
        imageView.setClipToOutline(true);
        imageView.setOutlineProvider(ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, coverCornerRadius()));
        row.addView(imageView, LayoutHelper.createLinear(68, 68, 0, 0, 12, 0));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

        nameView = new TextView(context);
        nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        nameView.setTypeface(AndroidUtilities.bold());
        nameView.setSingleLine(true);
        nameView.setEllipsize(TextUtils.TruncateAt.END);
        NotificationCenter.listenEmojiLoading(nameView);
        texts.addView(nameView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        artistView = new TextView(context);
        artistView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        artistView.setSingleLine(true);
        artistView.setEllipsize(TextUtils.TruncateAt.END);
        artistView.setAlpha(0.6f);
        NotificationCenter.listenEmojiLoading(artistView);
        texts.addView(artistView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        applyColors();
    }

    public void setOnCardClickListener(Runnable listener) {
        onCardClick = listener;
    }

    public void setCurrentAccount(int account) {
        if (currentAccount == account) {
            return;
        }
        boolean attached = isAttachedToWindow();
        if (attached) {
            removeObservers();
        }
        currentAccount = account;
        if (attached) {
            addObservers();
            updatePlayingState();
        }
    }

    public void setBubbleColor(int color) {
        if (bubbleColor == color) {
            return;
        }
        bubbleColor = color;
        applyColors();
    }

    public void set(TLRPC.Document document, long emojiDocumentId) {
        if (document == null) {
            return;
        }
        CharSequence title = ProfileMusicView.getTitle(document);
        CharSequence author = ProfileMusicView.getAuthor(document);
        if (TextUtils.isEmpty(title)) {
            title = LocaleController.getString(R.string.AudioUnknownTitle);
        }
        if (TextUtils.isEmpty(author)) {
            author = LocaleController.getString(R.string.AudioUnknownArtist);
        }
        nameView.setText(Emoji.replaceEmoji(title, nameView.getPaint().getFontMetricsInt(), false));
        artistView.setText(Emoji.replaceEmoji(author, artistView.getPaint().getFontMetricsInt(), false));

        long emojiId = emojiDocumentId != 0 ? emojiDocumentId : MUSIC_EMOJI_ID;
        if (emojiId != currentEmojiId) {
            currentEmojiId = emojiId;
            emoji.set(emojiId, true);
        }

        if (document.id != currentDocumentId) {
            currentDocumentId = document.id;
            applyCover(document);
        }
        updatePlayingState();
    }

    private void applyCover(TLRPC.Document document) {
        TLRPC.PhotoSize thumb = FileLoader.getClosestPhotoSizeWithSize(document.thumbs, 1000);
        ImageLocation location = thumb != null ? ImageLocation.getForDocument(thumb, document) : null;
        String artworkUrl = location == null ? MessageObject.getArtworkUrl(document, false) : null;
        hasCover = location != null || !TextUtils.isEmpty(artworkUrl);
        if (location != null) {
            imageView.setImage(location, null, (Drawable) null, 0, document);
        } else if (!TextUtils.isEmpty(artworkUrl)) {
            imageView.setImage(ImageLocation.getForPath(artworkUrl), "300_300", (Drawable) null, 0, null);
        } else {
            imageView.setImageResource(R.drawable.nocover_big, getThemedColor(Theme.key_player_button));
        }
        applyColors();
    }

    private void applyColors() {
        final int base = bubbleColor != 0 ? bubbleColor : getThemedColor(Theme.key_windowBackgroundWhite);
        accentColor = adjustHsl(base, 1.6f);
        final int textColor = AndroidUtilities.computePerceivedBrightness(base) < 0.45f
                ? Color.WHITE
                : getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
        background.mutate();
        background.setColors(new int[]{base, adjustHsl(base, 1.3f)});
        nameView.setTextColor(textColor);
        artistView.setTextColor(textColor);
        cardLayout.invalidate();
    }

    private float coverCornerRadius() {
        return dpf2(8);
    }

    private int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    private static int adjustHsl(int color, float luminance) {
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(color, hsl);
        hsl[2] = Math.min(hsl[2] * luminance, 1f);
        return ColorUtils.HSLToColor(hsl);
    }

    private static void drawPattern(Canvas canvas, Drawable pattern, float w, float h, float alpha) {
        if (alpha <= 0) {
            return;
        }
        for (int i = 0; i < PATTERN.length; i += 4) {
            final float x = dpf2(PATTERN[i]) + w;
            final float y = dpf2(PATTERN[i + 1]) + h / 2f;
            final float size = dpf2(PATTERN[i + 2]) / 2f;
            pattern.setBounds((int) (x - size), (int) (y - size), (int) (x + size), (int) (y + size));
            pattern.setAlpha((int) (255 * alpha * PATTERN[i + 3]));
            pattern.draw(canvas);
        }
    }

    private void addObservers() {
        NotificationCenter notificationCenter = NotificationCenter.getInstance(currentAccount);
        notificationCenter.addObserver(this, NotificationCenter.messagePlayingPlayStateChanged);
        notificationCenter.addObserver(this, NotificationCenter.messagePlayingDidStart);
        notificationCenter.addObserver(this, NotificationCenter.messagePlayingDidReset);
    }

    private void removeObservers() {
        NotificationCenter notificationCenter = NotificationCenter.getInstance(currentAccount);
        notificationCenter.removeObserver(this, NotificationCenter.messagePlayingPlayStateChanged);
        notificationCenter.removeObserver(this, NotificationCenter.messagePlayingDidStart);
        notificationCenter.removeObserver(this, NotificationCenter.messagePlayingDidReset);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        updatePlayingState();
    }

    private void updatePlayingState() {
        boolean playing = false;
        if (currentDocumentId != -1 && currentDocumentId != 0) {
            try {
                MessageObject playingObject = MediaController.getInstance().getPlayingMessageObject();
                if (playingObject != null && playingObject.messageOwner != null &&
                        playingObject.messageOwner.media instanceof TLRPC.TL_messageMediaDocument) {
                    TLRPC.Document document = ((TLRPC.TL_messageMediaDocument) playingObject.messageOwner.media).document;
                    playing = document != null && document.id == currentDocumentId &&
                            MediaController.getInstance().isPlayingMessage(playingObject) &&
                            !MediaController.getInstance().isMessagePaused();
                }
            } catch (Throwable ignore) {
            }
        }
        if (playing != playingDim) {
            playingDim = playing;
            cardLayout.animate().cancel();
            cardLayout.setAlpha(1f);
            bubbleColor = getThemedColor(Theme.key_windowBackgroundWhite);
            applyColors();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        emoji.attach();
        addObservers();
        updatePlayingState();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        emoji.detach();
        removeObservers();
    }
}
