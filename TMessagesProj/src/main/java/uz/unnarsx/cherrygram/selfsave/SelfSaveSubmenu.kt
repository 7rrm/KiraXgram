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

package uz.unnarsx.cherrygram.selfsave

import android.widget.LinearLayout
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBarMenuSubItem
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.LayoutHelper
import uz.unnarsx.cherrygram.selfsave.SelfSaveService

/**
 * The "حرق وحفظ" (burn and save) submenu.
 * Opened from the menu entry; exactly three options, no substitute dialog.
 */
object SelfSaveSubmenu {

    fun open(chatActivity: ChatActivity, message: MessageObject, type: Int) {
        val popupWindow = chatActivity.scrimPopupWindow ?: return
        val layout = popupWindow.getContentView() as? ActionBarPopupWindow.ActionBarPopupWindowLayout ?: return
        val context = chatActivity.parentActivity ?: return
        val linearLayout = LinearLayout(context)
        linearLayout.orientation = LinearLayout.VERTICAL

        val backCell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
        backCell.setItemHeight(46)
        backCell.setTextAndIcon(getString(R.string.X5SelfSaveMenu), R.drawable.msg_arrow_back)
        backCell.setOnClickListener {
            layout.swipeBack?.closeForeground()
        }
        linearLayout.addView(backCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val options = arrayOf(
            Triple(R.string.X5SelfSaveSubSaveSaved, R.drawable.msg_saved, "saved"),
            Triple(R.string.X5SelfSaveSubSaveDevice, R.drawable.msg_gallery, "device"),
            Triple(R.string.X5SelfSaveSubBurnOnly, R.drawable.filled_fire, "burn")
        )

        options.forEach { (textRes, iconRes, kind) ->
            linearLayout.addView(
                android.view.View(context),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, dp(8f))
            )
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, false, false, chatActivity.resourceProvider)
            cell.setItemHeight(52)
            cell.setTextAndIcon(getString(textRes), iconRes)
            cell.setOnClickListener {
                layout.swipeBack?.closeForeground()
                chatActivity.closeMenu()
                when (kind) {
                    "saved" -> SelfSaveService.saveToSavedMessagesThenBurn(chatActivity, message, type)
                    "device" -> SelfSaveService.saveDeviceThenBurn(chatActivity, message, type)
                    else -> SelfSaveService.burnOnly(chatActivity, message)
                }
            }
            linearLayout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        val foregroundIndex = layout.addViewToSwipeBack(linearLayout)
        layout.swipeBack?.openForeground(foregroundIndex)
    }
}
