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
import android.view.View
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBarMenuSubItem
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.BulletinFactory
import uz.unnarsx.cherrygram.selfsave.SelfSaveService

/**
 * The "حرق وحفظ" (burn and save) submenu.
 * Opened from the menu entry; exactly three options, no substitute dialog.
 */
object SelfSaveSubmenu {

    fun open(chatActivity: ChatActivity, message: MessageObject, type: Int) {
        val popupWindow = chatActivity.scrimPopupWindow ?: return
        val layout = popupWindow.getContentView() as? ActionBarPopupWindow.ActionBarPopupWindowLayout ?: return
        val swipeBack = layout.getSwipeBack() ?: return

        val context = chatActivity.parentActivity ?: return
        val linearLayout = LinearLayout(context)
        linearLayout.orientation = LinearLayout.VERTICAL

        val backCell = ActionBarMenuSubItem(context, true, false, chatActivity.resourceProvider)
        backCell.setItemHeight(46)
        backCell.setTextAndIcon(getString(R.string.X5SelfSaveMenu), R.drawable.msg_arrow_back)
        backCell.setOnClickListener {
            swipeBack.closeForeground()
        }
        linearLayout.addView(backCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val gapParams = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8)
        val gap = View(context)

        val options = listOf(
            Triple(R.string.X5SelfSaveSubSaveSaved, R.drawable.msg_saved) {
                SelfSaveService.saveToSavedMessagesThenBurn(chatActivity, message, type)
            },
            Triple(R.string.X5SelfSaveSubSaveDevice, R.drawable.msg_gallery) {
                SelfSaveService.saveDeviceThenBurn(chatActivity, message, type)
            },
            Triple(R.string.X5SelfSaveSubBurnOnly, R.drawable.filled_fire) {
                SelfSaveService.burnOnly(chatActivity, message)
                if (BulletinFactory.canShowBulletin(chatActivity)) {
                    BulletinFactory.of(chatActivity).createSimpleBulletin(R.raw.fire_on, getString(R.string.X5SelfSaveBurned)).show()
                }
            }
        )

        options.forEach { (textRes, iconRes, action) ->
            linearLayout.addView(gap, gapParams)
            val cell = ActionBarMenuSubItem(context, false, false, chatActivity.resourceProvider)
            cell.setItemHeight(52)
            cell.setTextAndIcon(getString(textRes), iconRes)
            cell.setOnClickListener {
                swipeBack.closeForeground()
                chatActivity.closeMenu()
                action()
            }
            linearLayout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        val foregroundIndex = layout.addViewToSwipeBack(linearLayout)
        swipeBack.openForeground(foregroundIndex)
    }
}
