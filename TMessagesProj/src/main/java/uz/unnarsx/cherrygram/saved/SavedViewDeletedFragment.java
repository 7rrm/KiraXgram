package uz.unnarsx.cherrygram.saved;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.text.style.URLSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatMessageSharedResources;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EmbedBottomSheet;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.Components.StickersAlert;
import org.telegram.ui.Components.URLSpanMono;
import org.telegram.ui.Components.URLSpanNoUnderline;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.ui.DialogsActivity;

/** Separate page listing only the archived deleted messages of one dialog,
 *  like exteraless AyuViewDeleted. The chat itself is left unchanged. */
public class SavedViewDeletedFragment extends BaseFragment {
    private static final int OPTION_COPY = 1;
    private static final int OPTION_SHOW_IN_CHAT = 2;
    private static final int OPTION_DELETE = 3;

    private final long dialogId;
    private final ChatMessageSharedResources sharedResources;
    private final Theme.ResourcesProvider resourcesProvider;
    private SizeNotifierFrameLayout fragmentView;
    private RecyclerListView listView;
    private LinearLayoutManager layoutManager;
    private TextView emptyView;
    private final ArrayList<TLRPC.Message> messages = new ArrayList<>();
    private final ArrayList<MessageObject> messageObjects = new ArrayList<>();
    private final ArrayList<Integer> filtered = new ArrayList<>();
    private boolean loaded;
    private String searchQuery = "";

    private final PhotoViewer.PhotoViewerProvider provider =
            new PhotoViewer.EmptyPhotoViewerProvider() {
                @Override
                public PhotoViewer.PlaceProviderObject getPlaceForPhoto(
                        MessageObject messageObject,
                        TLRPC.FileLocation fileLocation,
                        int index,
                        boolean needPreview,
                        boolean closing) {
                    if (listView == null || messageObject == null) return null;
                    for (int a = 0; a < listView.getChildCount(); a++) {
                        View view = listView.getChildAt(a);
                        if (view instanceof ChatMessageCell) {
                            MessageObject message =
                                    ((ChatMessageCell) view).getMessageObject();
                            if (message != null && message.getId() == messageObject.getId()) {
                                ImageReceiver imageReceiver =
                                        ((ChatMessageCell) view).getPhotoImage();
                                if (imageReceiver != null) {
                                    int[] coords = new int[2];
                                    view.getLocationInWindow(coords);
                                    PhotoViewer.PlaceProviderObject object =
                                            new PhotoViewer.PlaceProviderObject();
                                    object.viewX = coords[0];
                                    object.viewY = coords[1];
                                    object.parentView = listView;
                                    object.imageReceiver = imageReceiver;
                                    object.thumb = imageReceiver.getBitmapSafe();
                                    object.radius = imageReceiver.getRoundRadius(true);
                                    object.isEvent = true;
                                    return object;
                                }
                            }
                        }
                    }
                    return null;
                }
            };

    private final ChatMessageCell.ChatMessageCellDelegate delegate =
            new ChatMessageCell.ChatMessageCellDelegate() {
                @Override
                public boolean canPerformActions() {
                    return true;
                }

                @Override
                public void didPressUserAvatar(
                        ChatMessageCell cell, TLRPC.User user, float touchX, float touchY,
                        boolean asForward) {
                    if (user != null && user.id != getUserConfig().getClientUserId()) {
                        getMessagesController()
                                .openChatOrProfileWith(
                                        user, null, SavedViewDeletedFragment.this, 0, false);
                    }
                }

                @Override
                public void didPressChannelAvatar(
                        ChatMessageCell cell, TLRPC.Chat chat, int postId, float touchX,
                        float touchY, boolean asForward) {
                    if (chat != null && -chat.id != dialogId) {
                        Bundle args = new Bundle();
                        args.putLong("chat_id", chat.id);
                        if (postId != 0) {
                            args.putInt("message_id", postId);
                        }
                        if (getMessagesController().checkCanOpenChat(args, SavedViewDeletedFragment.this)) {
                            presentFragment(new ChatActivity(args), true);
                        }
                    }
                }

                @Override
                public void didPressImage(
                        ChatMessageCell cell, float x, float y, boolean fullPreview) {
                    MessageObject message = cell.getMessageObject();
                    if (message == null) return;
                    if (message.getInputStickerSet() != null) {
                        showDialog(
                                new StickersAlert(
                                        getParentActivity(),
                                        SavedViewDeletedFragment.this,
                                        message.getInputStickerSet(),
                                        null,
                                        null,
                                        false));
                    } else if (message.isVideo()
                            || message.type == MessageObject.TYPE_PHOTO
                            || message.type == MessageObject.TYPE_TEXT
                                    && !message.isWebpageDocument()
                            || message.isGif()) {
                        PhotoViewer.getInstance().setParentActivity(SavedViewDeletedFragment.this);
                        PhotoViewer.getInstance().openPhoto(message, null, 0, 0, 0, provider);
                    }
                }

                @Override
                public void needOpenWebView(
                        MessageObject message, String url, String title, String description,
                        String originalUrl, int w, int h) {
                    EmbedBottomSheet.show(
                            SavedViewDeletedFragment.this, message, provider, title, description,
                            originalUrl, url, w, h, false);
                }

                @Override
                public void didPressUrl(
                        ChatMessageCell cell, final CharacterStyle url, boolean longPress) {
                    if (url == null) return;
                    if (url instanceof URLSpanMono) {
                        ((URLSpanMono) url).copyToClipboard();
                        if (getParentActivity() != null
                                && AndroidUtilities.shouldShowClipboardToast()) {
                            Toast.makeText(
                                            getParentActivity(),
                                            getString(R.string.TextCopied),
                                            Toast.LENGTH_SHORT)
                                    .show();
                        }
                    } else if (url instanceof URLSpanUserMention) {
                        long peerId = Utilities.parseLong(((URLSpanUserMention) url).getURL());
                        if (peerId > 0) {
                            TLRPC.User user = getMessagesController().getUser(peerId);
                            if (user != null) {
                                getMessagesController()
                                        .openChatOrProfileWith(
                                                user, null, SavedViewDeletedFragment.this, 0,
                                                false);
                            }
                        } else if (peerId < 0) {
                            TLRPC.Chat chat = getMessagesController().getChat(-peerId);
                            if (chat != null) {
                                getMessagesController()
                                        .openChatOrProfileWith(
                                                null, chat, SavedViewDeletedFragment.this, 0,
                                                false);
                            }
                        }
                    } else if (url instanceof URLSpanNoUnderline) {
                        String str = ((URLSpanNoUnderline) url).getURL();
                        if (str.startsWith("@")) {
                            getMessagesController()
                                    .openByUserName(
                                            str.substring(1),
                                            SavedViewDeletedFragment.this, 0);
                        } else if (str.startsWith("#")) {
                            DialogsActivity fragment = new DialogsActivity(null);
                            fragment.setSearchString(str);
                            presentFragment(fragment);
                        }
                    } else {
                        final String urlFinal = ((URLSpan) url).getURL();
                        if (longPress) {
                            BottomSheet.Builder builder =
                                    new BottomSheet.Builder(getParentActivity());
                            builder.setTitle(urlFinal);
                            builder.setItems(
                                    new CharSequence[] {
                                        getString(R.string.Open), getString(R.string.Copy)
                                    },
                                    (dialog, which) -> {
                                        if (which == 0) {
                                            Browser.openUrl(getParentActivity(), urlFinal, true);
                                        } else if (which == 1) {
                                            String url1 = urlFinal;
                                            if (url1.startsWith("mailto:")) {
                                                url1 = url1.substring(7);
                                            } else if (url1.startsWith("tel:")) {
                                                url1 = url1.substring(4);
                                            }
                                            AndroidUtilities.addToClipboard(url1);
                                        }
                                    });
                            showDialog(builder.create());
                        } else {
                            Browser.openUrl(getParentActivity(), urlFinal, true);
                        }
                    }
                }

                @Override
                public void didPressReplyMessage(
                        ChatMessageCell cell, int id, float x, float y, boolean longpress) {
                    MessageObject messageObject = cell.getMessageObject();
                    if (messageObject == null || messageObject.replyMessageObject == null) {
                        return;
                    }
                    int replyId = messageObject.replyMessageObject.getRealId();
                    for (int i = 0; i < filtered.size(); i++) {
                        if (createMessageObject(filtered.get(i)).getRealId() == replyId) {
                            if (layoutManager != null) {
                                layoutManager.scrollToPositionWithOffset(i, 0);
                            }
                            return;
                        }
                    }
                    openChatAtMessage(replyId);
                }

                @Override
                public boolean needPlayMessage(
                        ChatMessageCell cell, MessageObject messageObject, boolean muted) {
                    if (messageObject.isVoice() || messageObject.isRoundVideo()) {
                        boolean result =
                                MediaController.getInstance().playMessage(messageObject, muted);
                        MediaController.getInstance().setVoiceMessagesPlaylist(null, false);
                        return result;
                    } else if (messageObject.isMusic()) {
                        return MediaController.getInstance()
                                .setPlaylist(getFilteredMessageObjects(), messageObject, 0);
                    }
                    return false;
                }

                @Override
                public void didLongPress(ChatMessageCell cell, float x, float y) {
                    showMessageMenu(cell);
                }
            };

    public SavedViewDeletedFragment(
            long dialogId,
            ChatMessageSharedResources sharedResources,
            Theme.ResourcesProvider resourcesProvider) {
        this.dialogId = dialogId;
        this.sharedResources = sharedResources;
        this.resourcesProvider = resourcesProvider;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        Theme.createChatResources(context, false);
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(peerTitle());
        actionBar.setSubtitle(countString(0));
        actionBar.setActionBarMenuOnItemClick(
                new ActionBar.ActionBarMenuOnItemClick() {
                    @Override
                    public void onItemClick(int id) {
                        if (id == -1) {
                            finishFragment();
                        }
                    }
                });

        ActionBarMenu menu = actionBar.createMenu();
        ActionBarMenuItem searchItem =
                menu.addItem(0, R.drawable.outline_header_search)
                        .setIsSearchField(true)
                        .setActionBarMenuItemSearchListener(
                                new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                                    @Override
                                    public void onSearchCollapse() {
                                        searchQuery = "";
                                        applyFilter();
                                    }

                                    @Override
                                    public void onSearchExpand() {}

                                    @Override
                                    public void onSearchPressed(EditText editText) {
                                        searchQuery = editText.getText().toString();
                                        applyFilter();
                                    }
                                });
        searchItem.setSearchFieldHint(getString(R.string.Search));

        // This fragment is laid out below the action bar instead of behind it,
        // so the wallpaper must not reserve action/status bar height again.
        fragmentView =
                new SizeNotifierFrameLayout(context) {
                    @Override
                    protected boolean isActionBarVisible() {
                        return false;
                    }

                    @Override
                    protected boolean isStatusBarVisible() {
                        return false;
                    }
                };
        fragmentView.setBackgroundImage(
                Theme.getCachedWallpaper(), Theme.isWallpaperMotion());

        listView = new RecyclerListView(context);
        layoutManager =
                new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false);
        listView.setLayoutManager(layoutManager);
        listView.setVerticalScrollbarPosition(
                LocaleController.isRTL
                        ? RecyclerListView.SCROLLBAR_POSITION_LEFT
                        : RecyclerListView.SCROLLBAR_POSITION_RIGHT);
        listView.setAdapter(new ListAdapter());
        listView.addOnScrollListener(
                new RecyclerView.OnScrollListener() {
                    @Override
                    public void onScrollStateChanged(
                            @NonNull RecyclerView recyclerView, int newState) {
                        if (newState == RecyclerView.SCROLL_STATE_DRAGGING
                                && getParentActivity() != null) {
                            AndroidUtilities.hideKeyboard(
                                    getParentActivity().getCurrentFocus());
                        }
                    }
                });

        emptyView = new TextView(context);
        emptyView.setText(getString(R.string.X5SavedNoDeleted));
        emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        emptyView.setTextSize(16);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setVisibility(View.GONE);

        fragmentView.addView(
                listView,
                LayoutHelper.createFrame(
                        LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        fragmentView.addView(
                emptyView,
                LayoutHelper.createFrame(
                        LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        SavedAppearance.suppressDim = true;
        if (!loaded) {
            load();
        }
    }

    @Override
    public void onPause() {
        SavedAppearance.suppressDim = false;
        super.onPause();
    }

    @Override
    public void onFragmentDestroy() {
        SavedAppearance.suppressDim = false;
        super.onFragmentDestroy();
    }

    private String peerTitle() {
        if (dialogId > 0) {
            TLRPC.User user = getMessagesController().getUser(dialogId);
            if (user != null) return UserObject.getUserName(user);
        } else if (!DialogObject.isEncryptedDialog(dialogId)) {
            TLRPC.Chat chat = getMessagesController().getChat(-dialogId);
            if (chat != null) return chat.title;
        }
        return getString(R.string.X5SavedViewDeleted).toString();
    }

    private String countString(int count) {
        return getString(R.string.X5SavedDeletedMessagesCount)
                .toString()
                .replace("%d", Integer.toString(count));
    }

    private void load() {
        SavedArchive.loadDeleted(
                currentAccount,
                dialogId,
                data -> {
                    if (listView == null) return;
                    messages.clear();
                    messageObjects.clear();
                    messages.addAll(data.messages());
                    for (int i = 0; i < messages.size(); i++) {
                        messageObjects.add(null);
                    }
                    if (!data.users().isEmpty()) {
                        getMessagesController().putUsers(data.users(), false);
                    }
                    if (!data.chats().isEmpty()) {
                        getMessagesController().putChats(data.chats(), false);
                    }
                    loaded = true;
                    applyFilter();
                    if (!filtered.isEmpty()) {
                        int last = filtered.size() - 1;
                        listView.post(
                                () -> {
                                    if (layoutManager != null) {
                                        layoutManager.scrollToPosition(last);
                                    }
                                });
                    }
                });
    }

    private void applyFilter() {
        filtered.clear();
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase();
        for (int i = 0; i < messages.size(); i++) {
            TLRPC.Message m = messages.get(i);
            if (q.isEmpty() || (m.message != null && m.message.toLowerCase().contains(q))) {
                filtered.add(i);
            }
        }
        if (listView != null && listView.getAdapter() != null) {
            listView.getAdapter().notifyDataSetChanged();
        }
        if (actionBar != null) {
            actionBar.setSubtitle(
                    countString(
                            TextUtils.isEmpty(searchQuery)
                                    ? messages.size()
                                    : filtered.size()));
        }
        if (emptyView != null) {
            emptyView.setVisibility(
                    loaded && filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private MessageObject createMessageObject(int index) {
        MessageObject messageObject = messageObjects.get(index);
        if (messageObject == null) {
            messageObject =
                    new MessageObject(currentAccount, messages.get(index), false, true);
            messageObjects.set(index, messageObject);
        }
        return messageObject;
    }

    private ArrayList<MessageObject> getFilteredMessageObjects() {
        ArrayList<MessageObject> result = new ArrayList<>();
        for (int i = 0; i < filtered.size(); i++) {
            result.add(createMessageObject(filtered.get(i)));
        }
        return result;
    }

    private void openChatAtMessage(int messageId) {
        if (messageId == 0 || DialogObject.isEncryptedDialog(dialogId)) return;
        Bundle args = new Bundle();
        if (dialogId > 0) {
            args.putLong("user_id", dialogId);
        } else {
            args.putLong("chat_id", -dialogId);
        }
        args.putInt("message_id", messageId);
        if (getMessagesController().checkCanOpenChat(args, this)) {
            presentFragment(new ChatActivity(args));
        }
    }

    private void showMessageMenu(ChatMessageCell cell) {
        MessageObject message = cell.getMessageObject();
        if (message == null || getParentActivity() == null) return;
        String text = message.messageOwner != null ? message.messageOwner.message : null;
        ArrayList<CharSequence> items = new ArrayList<>();
        ArrayList<Integer> options = new ArrayList<>();
        if (!TextUtils.isEmpty(text)) {
            items.add(getString(R.string.Copy));
            options.add(OPTION_COPY);
        }
        if (!DialogObject.isEncryptedDialog(dialogId)) {
            items.add(getString(R.string.ShowInChat));
            options.add(OPTION_SHOW_IN_CHAT);
        }
        items.add(getString(R.string.Delete));
        options.add(OPTION_DELETE);

        BottomSheet.Builder builder = new BottomSheet.Builder(getParentActivity());
        builder.setTitle(getString(R.string.X5SavedViewDeleted));
        builder.setItems(
                items.toArray(new CharSequence[0]),
                (dialog, which) -> {
                    int option = options.get(which);
                    if (option == OPTION_COPY) {
                        AndroidUtilities.addToClipboard(text);
                        if (getParentActivity() != null
                                && AndroidUtilities.shouldShowClipboardToast()) {
                            Toast.makeText(
                                            getParentActivity(),
                                            getString(R.string.TextCopied),
                                            Toast.LENGTH_SHORT)
                                    .show();
                        }
                    } else if (option == OPTION_SHOW_IN_CHAT) {
                        openChatAtMessage(message.getRealId());
                    } else if (option == OPTION_DELETE) {
                        deleteMessage(message);
                    }
                });
        showDialog(builder.create());
    }

    private void deleteMessage(MessageObject message) {
        if (getParentActivity() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.Delete));
        builder.setMessage(getString(R.string.X5SavedDeleteOneConfirm));
        builder.setPositiveButton(
                getString(R.string.OK),
                (dialogInterface, w) ->
                        SavedArchive.deleteOne(
                                currentAccount,
                                dialogId,
                                message.getRealId(),
                                () -> {
                                    for (int i = 0; i < messages.size(); i++) {
                                        if (messages.get(i) == message.messageOwner) {
                                            messages.remove(i);
                                            messageObjects.remove(i);
                                            break;
                                        }
                                    }
                                    applyFilter();
                                }));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return filtered.size();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent, int viewType) {
            ChatMessageCell cell =
                    new ChatMessageCell(
                            parent.getContext(), currentAccount, true, sharedResources, resourcesProvider);
            cell.shouldCheckVisibleOnScreen = false;
            cell.isChat = true;
            cell.setDelegate(delegate);
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            ChatMessageCell cell = (ChatMessageCell) holder.itemView;
            MessageObject message = createMessageObject(filtered.get(position));
            message.forceAvatar = !message.isOutOwner();
            boolean pinnedBottom = false;
            boolean pinnedTop = false;
            if (position + 1 < filtered.size()) {
                MessageObject next = createMessageObject(filtered.get(position + 1));
                pinnedBottom =
                        next.isOutOwner() == message.isOutOwner()
                                && next.getFromChatId() == message.getFromChatId()
                                && Math.abs(next.messageOwner.date - message.messageOwner.date)
                                        <= 5 * 60;
            }
            if (position > 0) {
                MessageObject prev = createMessageObject(filtered.get(position - 1));
                pinnedTop =
                        !(message.messageOwner.reply_markup
                                        instanceof TLRPC.TL_replyInlineMarkup)
                                && prev.isOutOwner() == message.isOutOwner()
                                && prev.getFromChatId() == message.getFromChatId()
                                && Math.abs(prev.messageOwner.date - message.messageOwner.date)
                                        <= 5 * 60;
            }
            cell.setMessageObject(message, null, pinnedBottom, pinnedTop, false);
            cell.setHighlighted(false);
            cell.setHighlightedText(searchQuery);
            cell.setAlpha(1f);
        }

        @Override
        public int getItemViewType(int position) {
            return 0;
        }
    }
}
