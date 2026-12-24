/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.Objects;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;

/** APK wv5. Drawable resource IDs resolved using the APK's resources.arsc table. */
public final class MessageMenuCompactView extends LinearLayout {
    private final ChatActivity chat;
    private final MessageObject messageObject;
    private final LinearLayout row;
    public MessageMenuCompactView(ChatActivity chat, MessageObject message, int optionCount,
            boolean reply, boolean replyDirectly, boolean edit, boolean forward,
            boolean copy, boolean copyPhoto, boolean copyLink, boolean delete) {
        super(chat.getContext());
        this.chat=chat;
        this.messageObject=message;
        setOrientation(VERTICAL);setGravity(Gravity.CENTER_HORIZONTAL);
        row=new LinearLayout(getContext());row.setOrientation(HORIZONTAL);row.setGravity(Gravity.CENTER);
        CherrygramMessagesConfig c=CherrygramMessagesConfig.INSTANCE;
        ArrayList<Action> actions=new ArrayList<>();
        if(reply && c.getShowReply()) actions.add(new Action(R.drawable.menu_reply,8,2036,true,replyDirectly));
        if(copy) actions.add(copyLink ? new Action(R.drawable.msg_copy,3,22) : new Action(R.drawable.msg_copy,3));
        else if(copyPhoto) {
            if(c.getShowCopyPhoto() || c.getShowCopyPhotoAsSticker()) {
                if(message==null || message.isSticker()) actions.add(copyLink ? new Action(R.drawable.msg_copy,2012,22) : new Action(R.drawable.msg_copy,2012));
                else actions.add(new Action(R.drawable.msg_copy,2012,2013,c.getShowCopyPhoto(),c.getShowCopyPhotoAsSticker()));
                if(copyLink)actions.add(new Action(R.drawable.msg_link,22));
            } else if(copyLink)actions.add(new Action(R.drawable.msg_link,22));
        } else if(copyLink)actions.add(new Action(R.drawable.msg_link,22));
        if(edit)actions.add(new Action(R.drawable.msg_edit,12));
        else if(delete)actions.add(new Action(R.drawable.msg_delete,1));
        if(forward && (c.getShowForward() || c.getShowForwardWoAuthorship())) actions.add(new Action(R.drawable.msg_forward,2,2017,forward,forward && c.getShowForwardWoAuthorship()));
        if(c.getShowJSON() && chat.getMessageMenuHelper().allowNewMessageMenu())actions.add(new Action(R.drawable.icon_json_solar,2022));
        // X5Gram: save-then-burn entry for self-destructing media; a plain press opens the three choices
        if(chat.allowSelfDestructMediaEntry(message)) {
            boolean unlocked=chat.isSelfDestructMediaUnlocked();
            actions.add(new Action(R.drawable.filled_fire,ChatActivity.OPTION_X5_BURN_MEDIA,null,unlocked,false,!unlocked));
        }
        if(!CherrygramAppearanceConfig.INSTANCE.ola() && !c.alo())actions.clear();
        for(Action action:actions)addAction(action);
        if(optionCount>0 && !actions.isEmpty())addView(chat.getMessageMenuHelper().createGap(getContext(),chat.getResourceProvider()),LayoutHelper.createLinear(-1,8));
        addView(row,LayoutHelper.createLinear(-2,-2,Gravity.CENTER_HORIZONTAL));
    }
    public static boolean allowCompactStyle() {
        return CherrygramMessagesConfig.INSTANCE.getMsgMenuItemsCompactView() &&
            (DonatesManager.INSTANCE.checkAllDonatedAccounts() || DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace());
    }
    private void addAction(Action action) {
        FrameLayout frame=new FrameLayout(getContext());ImageView icon=new ImageView(getContext());
        int pad=AndroidUtilities.dp(8);icon.setPadding(pad,pad,pad,pad);icon.setScaleType(ImageView.ScaleType.CENTER);
        Drawable drawable=Objects.requireNonNull(ContextCompat.getDrawable(getContext(),action.icon));icon.setImageDrawable(drawable.mutate());
        int color=chat.getThemedColor(Theme.key_actionBarDefaultSubmenuItemIcon);
        icon.setBackground(Theme.createSelectorDrawable(Theme.multAlpha(chat.getThemedColor(Theme.key_actionBarDefaultSubmenuItem),0.1f),1));
        icon.setColorFilter(new PorterDuffColorFilter(color,PorterDuff.Mode.SRC_IN));
        frame.addView(icon,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        if(action.secondary!=null && action.secondaryEnabled) {
            View dot=new View(getContext());int size=AndroidUtilities.dp(4);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(size,size,Gravity.BOTTOM|Gravity.END);
            lp.setMargins(0,0,size,size);dot.setLayoutParams(lp);dot.setBackground(Theme.createCircleDrawable((int)(size/2f),color));frame.addView(dot);
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);int margin=AndroidUtilities.dp(6);lp.setMargins(margin,margin,margin,margin);
        row.addView(frame,lp);
        if(!action.enabled&&!action.locked){icon.setAlpha(0.4f);return;}
        if(action.primary==ChatActivity.OPTION_X5_BURN_MEDIA){
            // locked runs stay dimmed but still answer, so the subscription notice can be shown
            if(action.locked)icon.setAlpha(0.4f);
            icon.setOnClickListener(v->chat.openSelfDestructBurnMenu(messageObject));
            return;
        }
        icon.setOnClickListener(v->chat.processSelectedOption(action.primary));
        if(action.secondary!=null && action.secondaryEnabled){
            ScaleStateListAnimator.apply(icon,0.1f,1.5f);
            icon.setOnLongClickListener(v->{chat.processSelectedOption(action.secondary);return true;});
        }
    }
    private static final class Action {
        final int icon,primary;final Integer secondary;final boolean enabled,secondaryEnabled,locked;
        Action(int icon,int primary){this(icon,primary,null,true,false,false);}
        Action(int icon,int primary,int secondary){this(icon,primary,Integer.valueOf(secondary),true,true,false);}
        Action(int icon,int primary,Integer secondary,boolean enabled,boolean secondaryEnabled){this(icon,primary,secondary,enabled,secondaryEnabled,false);}
        Action(int icon,int primary,Integer secondary,boolean enabled,boolean secondaryEnabled,boolean locked){this.icon=icon;this.primary=primary;this.secondary=secondary;this.enabled=enabled;this.secondaryEnabled=secondaryEnabled;this.locked=locked;}
    }
}
