/* Adapted for X5Gram from exteraless/exteraless, commit 13ffa838d1cc8ac34a297913e44b6fd6c8cb8516.
 * Original source and licensing: https://github.com/exteraless/exteraless .
 * Changes: independent X5Gram configuration, full-subscription gates and host integration.
 */
package uz.unnarsx.cherrygram.material;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

import uz.unnarsx.cherrygram.material.MaterialConfig;
import uz.unnarsx.cherrygram.material.PlayerConfigItem;

public final class PlayerStyle {

    public static final int COVER_CARD = 0;
    public static final int COVER_WIDE = 1;
    public static final int COVER_FULL = 2;
    public static final int COVER_DISC = 3;

    public static final int BLOCK_PROGRESS = 0;
    public static final int BLOCK_CONTROLS = 1;
    public static final int BLOCK_ACTIONS = 2;

    public static final int ACTIONS_BUTTONS = 0;
    public static final int ACTIONS_ISLAND = 1;

    public static final int COLORS_COVER = 0;
    public static final int COLORS_THEME = 1;

    public static final int BACKGROUND_SOLID = 0;
    public static final int BACKGROUND_GRADIENT = 1;
    public static final int BACKGROUND_BLUR = 2;

    public static final int MINI_COVER_ROUNDED = 0;
    public static final int MINI_COVER_ROUND = 1;
    public static final int MINI_COVER_HIDDEN = 2;

    public static final int MINI_SHAPE_ROUNDED = 0;
    public static final int MINI_SHAPE_PILL = 1;
    public static final int MINI_SHAPE_SQUARE = 2;

    public static final int MINI_PROGRESS_RING = 0;
    public static final int MINI_PROGRESS_LINE = 1;
    public static final int MINI_PROGRESS_NONE = 2;
    public static final int MINI_PROGRESS_BORDER = 3;

    public static final int COVER_SIZE_MIN = 60;
    public static final int COVER_SIZE_MAX = 100;
    public static final int COVER_RADIUS_MAX = 48;

    private static final int[] DEFAULT_ORDER = {BLOCK_PROGRESS, BLOCK_CONTROLS, BLOCK_ACTIONS};

    private PlayerStyle() {
    }

    private static PlayerConfigItem item(PlayerConfigItem item) {
        MaterialConfig.ensureLoaded();
        return item;
    }

    public static int coverStyle() {
        int value = item(MaterialConfig.playerCoverStyle).Int();
        return value < COVER_CARD || value > COVER_DISC ? COVER_CARD : value;
    }

    public static float coverSize() {
        int value = item(MaterialConfig.playerCoverSize).Int();
        return Math.max(COVER_SIZE_MIN, Math.min(COVER_SIZE_MAX, value)) / 100f;
    }

    public static int coverRadiusDp() {
        int value = item(MaterialConfig.playerCoverRadius).Int();
        return Math.max(0, Math.min(COVER_RADIUS_MAX, value));
    }

    public static boolean discSpin() {
        return item(MaterialConfig.playerDiscSpin).Bool();
    }

    public static boolean coverSwipe() {
        return item(MaterialConfig.playerCoverSwipe).Bool();
    }

    public static boolean coverExtend() {
        return item(MaterialConfig.playerCoverExtend).Bool();
    }

    public static boolean titleCentered() {
        return item(MaterialConfig.playerTitleAlign).Int() == 1;
    }

    public static int titleSize() {
        int value = item(MaterialConfig.playerTitleSize).Int();
        return Math.max(0, Math.min(2, value));
    }

    public static boolean titleAbove() {
        int style = coverStyle();
        return (style == COVER_CARD || style == COVER_DISC) && item(MaterialConfig.playerTitleAbove).Bool();
    }

    public static int[] order() {
        String raw = item(MaterialConfig.playerOrder).String();
        if (TextUtils.isEmpty(raw)) {
            return DEFAULT_ORDER.clone();
        }
        List<Integer> result = new ArrayList<>(3);
        for (String part : raw.split(",")) {
            try {
                int block = Integer.parseInt(part.trim());
                if (block >= BLOCK_PROGRESS && block <= BLOCK_ACTIONS && !result.contains(block)) {
                    result.add(block);
                }
            } catch (NumberFormatException ignore) {
            }
        }
        for (int block : DEFAULT_ORDER) {
            if (!result.contains(block)) {
                result.add(block);
            }
        }
        int[] out = new int[result.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = result.get(i);
        }
        return out;
    }

    public static void setOrder(int[] order) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < order.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(order[i]);
        }
        String value = sb.toString();
        item(MaterialConfig.playerOrder).setConfigString("0,1,2".equals(value) ? "" : value);
    }

    public static boolean showActions() {
        return item(MaterialConfig.playerShowActions).Bool();
    }

    public static boolean actionsIsland() {
        return item(MaterialConfig.playerActionsStyle).Int() == ACTIONS_ISLAND;
    }

    public static boolean showModes() {
        return item(MaterialConfig.playerShowModes).Bool();
    }

    public static boolean showLike() {
        return item(MaterialConfig.playerShowLike).Bool();
    }

    public static boolean showSource() {
        return item(MaterialConfig.playerShowSource).Bool();
    }

    public static boolean wavy() {
        return item(MaterialConfig.playerWavy).Bool();
    }

    public static float controlsScale() {
        switch (item(MaterialConfig.playerControlsSize).Int()) {
            case 0:
                return 0.84f;
            case 2:
                return 1.14f;
            default:
                return 1f;
        }
    }

    public static boolean themeColors() {
        return item(MaterialConfig.playerColors).Int() == COLORS_THEME;
    }

    public static int background() {
        int value = item(MaterialConfig.playerBackground).Int();
        return value < BACKGROUND_SOLID || value > BACKGROUND_BLUR ? BACKGROUND_SOLID : value;
    }

    private static int choice(PlayerConfigItem item, int max) {
        int value = item(item).Int();
        return value < 0 || value > max ? 0 : value;
    }

    public static int miniCover() {
        return choice(MaterialConfig.playerMiniCover, MINI_COVER_HIDDEN);
    }

    public static int miniShape() {
        return choice(MaterialConfig.playerMiniShape, MINI_SHAPE_SQUARE);
    }

    public static int miniProgress() {
        return choice(MaterialConfig.playerMiniProgress, MINI_PROGRESS_BORDER);
    }

    public static boolean miniThemeColors() {
        return item(MaterialConfig.playerMiniColors).Int() != COLORS_COVER;
    }

    public static boolean miniCompact() {
        return item(MaterialConfig.playerMiniCompact).Bool();
    }

    public static boolean miniArtist() {
        return item(MaterialConfig.playerMiniArtist).Bool();
    }

    public static boolean miniPrevious() {
        return item(MaterialConfig.playerMiniPrevious).Bool();
    }

    public static int bubbleShape() { return Math.min(1, Math.max(0, miniShape())); }
    public static boolean showSeekFive() { return item(MaterialConfig.playerShowSeekFive).Bool(); }
    public static boolean miniSeekFive() { return item(MaterialConfig.playerMiniSeekFive).Bool(); }

    public static boolean miniNext() {
        return item(MaterialConfig.playerMiniNext).Bool();
    }

    public static boolean miniClose() {
        return item(MaterialConfig.playerMiniClose).Bool();
    }

    public static boolean miniTop() {
        return item(MaterialConfig.playerMiniTop).Bool();
    }

    public static void reset() {
        for (PlayerConfigItem item : MaterialConfig.playerStyleItems()) {
            switch (item.type) {
                case PlayerConfigItem.configTypeBool:
                    item.setConfigBool((Boolean) item.defaultValue);
                    break;
                case PlayerConfigItem.configTypeInt:
                    item.setConfigInt((Integer) item.defaultValue);
                    break;
                case PlayerConfigItem.configTypeString:
                    item.setConfigString((String) item.defaultValue);
                    break;
            }
        }
    }
}
