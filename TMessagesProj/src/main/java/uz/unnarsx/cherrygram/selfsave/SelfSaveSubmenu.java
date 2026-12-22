/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.selfsave;

import android.view.View;
import android.widget.LinearLayout;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;

/**
 * The "حرق وحفظ" (burn and save) submenu.
 * Opened from the menu entry; exactly three options, no substitute dialog.
 */
public final class SelfSaveSubmenu {

  public static final int KIND_SAVED = 0;
  public static final int KIND_DEVICE = 1;
  public static final int KIND_BURN = 2;

  private SelfSaveSubmenu() {}

  public static void open(ChatActivity chatActivity, MessageObject message, int type) {
    if (chatActivity == null || message == null || message.messageOwner == null) return;
    ActionBarPopupWindow popupWindow = chatActivity.scrimPopupWindow;
    if (popupWindow == null) return;
    if (!(popupWindow.getContentView() instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout)) return;
    ActionBarPopupWindow.ActionBarPopupWindowLayout layout =
        (ActionBarPopupWindow.ActionBarPopupWindowLayout) popupWindow.getContentView();
    if (layout.getSwipeBack() == null) return;
    android.app.Activity context = chatActivity.getParentActivity();
    if (context == null) return;

    LinearLayout linearLayout = new LinearLayout(context);
    linearLayout.setOrientation(LinearLayout.VERTICAL);

    ActionBarMenuSubItem backCell = new ActionBarMenuSubItem(
        context, true, false, chatActivity.getResourceProvider());
    backCell.setItemHeight(46);
    backCell.setTextAndIcon(LocaleController.getString(R.string.X5SelfSaveMenu), R.drawable.msg_arrow_back);
    backCell.setOnClickListener(v -> {
      layout.getSwipeBack().closeForeground();
    });
    linearLayout.addView(backCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

    int[][] options = {
        {R.string.X5SelfSaveSubSaveSaved, R.drawable.msg_saved, KIND_SAVED},
        {R.string.X5SelfSaveSubSaveDevice, R.drawable.msg_gallery, KIND_DEVICE},
        {R.string.X5SelfSaveSubBurnOnly, R.drawable.filled_fire, KIND_BURN}
    };

    for (int[] opt : options) {
      final int textRes = opt[0];
      final int iconRes = opt[1];
      final int kind = opt[2];
      linearLayout.addView(new View(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, AndroidUtilities.dp(8f)));
      ActionBarMenuSubItem cell = new ActionBarMenuSubItem(context, false, false, chatActivity.getResourceProvider());
      cell.setItemHeight(52);
      cell.setTextAndIcon(LocaleController.getString(textRes), iconRes);
      cell.setOnClickListener(v -> {
        layout.getSwipeBack().closeForeground();
        chatActivity.closeMenu();
        switch (kind) {
          case KIND_SAVED:
            SelfSaveService.saveToSavedMessagesThenBurn(chatActivity, message, type);
            break;
          case KIND_DEVICE:
            SelfSaveService.saveDeviceThenBurn(chatActivity, message, type);
            break;
          default:
            SelfSaveService.burnOnly(chatActivity, message);
            break;
        }
      });
      linearLayout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    int foregroundIndex = layout.addViewToSwipeBack(linearLayout);
    layout.getSwipeBack().openForeground(foregroundIndex);
  }
}
