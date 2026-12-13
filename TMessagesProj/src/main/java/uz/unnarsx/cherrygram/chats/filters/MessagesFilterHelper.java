/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.filters;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;
import uz.unnarsx.cherrygram.premium.PremiumLicense;

/** APK pp6 reconstruction. Exclusion branch repaired against DEX, not JADX's broken Java. */
public final class MessagesFilterHelper {
    public static final MessagesFilterHelper INSTANCE = new MessagesFilterHelper();
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<ArrayList<String>>() {}.getType();
    private static final ConcurrentHashMap<Integer, Set<String>> EXCLUDED = new ConcurrentHashMap<>();
    private static final char[] MASK = {10252, 10338, 10385, 10280, 10277, 10286, 10321};
    private volatile TokenCache cached;
    private MessagesFilterHelper() {}

    private static final class TokenCache {
        final String input;
        final boolean translit;
        final List<String> plain, matching;
        TokenCache(String input, boolean translit) {
            this.input = input;
            this.translit = translit;
            plain = FilterTextEngine.tokens(input, false);
            matching = translit ? FilterTextEngine.tokens(input, true) : plain;
        }
    }

    private TokenCache tokens() {
        CherrygramMessagesConfig config = CherrygramMessagesConfig.INSTANCE;
        String input = config.getMsgFiltersElements();
        boolean translit = config.getMsgFiltersDetectTranslit();
        TokenCache result = cached;
        if (result == null || !result.input.equals(input) || result.translit != translit) {
            result = new TokenCache(input, translit);
            cached = result;
        }
        return result;
    }

    public String getExcludedList() { return "excluded_for_filters"; }
    public int getExcludedChatsCount() { return excluded(UserConfig.selectedAccount).size(); }
    public ArrayList<String> getArrayList(String key) { return getArrayList(key, UserConfig.selectedAccount); }
    public ArrayList<String> getArrayList(String key, int account) {
        if (getExcludedList().equals(key)) return new ArrayList<>(excluded(account));
        List<String> values = load(key, account);
        return new ArrayList<>(values != null ? values : defaults(account));
    }
    private List<String> defaults(int account) {
        long id = UserConfig.getInstance(account).clientUserId;
        return id != 0 ? Collections.singletonList(String.valueOf(id)) : Collections.emptyList();
    }
    private List<String> load(String key, int account) {
        String json = MessagesController.getMainSettings(account).getString(key, null);
        if (json != null && !json.isEmpty()) {
            try {
                ArrayList<String> result = GSON.fromJson(json, LIST_TYPE);
                return result != null ? new ArrayList<>(new LinkedHashSet<>(result)) : null;
            } catch (Exception e) { FileLog.e(e); }
        }
        return null;
    }
    private Set<String> excluded(int account) {
        Set<String> result = EXCLUDED.get(account);
        if (result != null) return result;
        List<String> loaded = load(getExcludedList(), account);
        result = new LinkedHashSet<>(loaded != null ? loaded : defaults(account));
        if (loaded != null || UserConfig.getInstance(account).clientUserId != 0) EXCLUDED.put(account, result);
        return result;
    }
    public void saveArrayList(ArrayList<String> values, String key) { saveArrayList(values, key, UserConfig.selectedAccount); }
    public void saveArrayList(ArrayList<String> values, String key, int account) {
        if (getExcludedList().equals(key)) EXCLUDED.put(account, new LinkedHashSet<>(values));
        MessagesController.getMainSettings(account).edit().putString(key, GSON.toJson(values)).apply();
    }

    private List<int[]> matches(MessageObject object) {
        String text = object != null && object.messageOwner != null ? object.messageOwner.message : null;
        if (text == null || text.isEmpty()) return Collections.emptyList();
        TokenCache cache = tokens();
        return FilterTextEngine.ranges(text, cache.matching, cache.translit,
            CherrygramMessagesConfig.INSTANCE.getMsgFiltersMatchExactWord());
    }
    private boolean entityMatches(MessageObject object) {
        if (!CherrygramMessagesConfig.INSTANCE.getMsgFiltersDetectEntities() || object == null ||
            object.messageOwner == null || object.messageOwner.message == null || object.messageOwner.entities == null) return false;
        String text = object.messageOwner.message;
        List<String> filters = tokens().plain;
        for (TLRPC.MessageEntity entity : object.messageOwner.entities) {
            String url = entity.url != null ? entity.url.toLowerCase(Locale.ROOT) : null;
            if (url != null) for (String token : filters) if (url.contains(token)) return true;
            int start = entity.offset, end = Math.min(start + entity.length, text.length());
            if (start >= 0 && start < end) {
                String value = text.substring(start, end).toLowerCase(Locale.ROOT);
                for (String token : filters) if (value.contains(token)) return true;
            }
        }
        return false;
    }
    private boolean isBlocked(int account, long id) {
        MessagesController controller = MessagesController.getInstance(account);
        TLRPC.UserFull full = controller.getUserFull(id);
        return (full != null && full.blocked) || controller.blockePeers.indexOfKey(id) >= 0;
    }
    private boolean isFromBlocked(MessageObject object) {
        if (isBlocked(object.currentAccount, object.getFromChatId())) return true;
        if (!object.isForwarded() || object.messageOwner.fwd_from == null || object.messageOwner.fwd_from.from_id == null) return false;
        return isBlocked(object.currentAccount, MessageObject.getPeerId(object.messageOwner.fwd_from.from_id));
    }
    public boolean shouldBlockMessage(MessageObject object) {
        CherrygramMessagesConfig config = CherrygramMessagesConfig.INSTANCE;
        if (!config.getEnableMsgFilters() || !PremiumLicense.isFeatureUnlocked(PremiumLicense.FEATURE_MESSAGE_FILTERS) || !config.alo()) return false;
        DonatesManager.INSTANCE.syncFeatureUsage(2);
        if (object.messageOwner == null || object.storyItem != null) return false;
        if (config.getMsgFiltersHideFromBlocked() && isFromBlocked(object)) return true;
        long id = object.getDialogId();
        Set<String> exclusions = excluded(object.currentAccount);
        // JADX misplaced the return here; verified both contains branches against DEX pp6.ᴓ.
        if (id != 0 && (exclusions.contains(String.valueOf(id)) || exclusions.contains("-" + id))) return false;
        MessagesController controller = MessagesController.getInstance(object.currentAccount);
        boolean exclude;
        if (DialogObject.isEncryptedDialog(id)) exclude = config.getExcludeUsers();
        else if (DialogObject.isUserDialog(id)) {
            TLRPC.User user = controller.getUser(id);
            exclude = user != null && user.bot ? config.getExcludeBots() : config.getExcludeUsers();
        } else if (DialogObject.isChatDialog(id)) {
            exclude = ChatObject.isChannelCG(controller.getChat(-id)) ? config.getExcludeChannels() : config.getExcludeGroups();
        } else exclude = false;
        return !exclude && !object.isOut() && !object.isOutOwner() && (!matches(object).isEmpty() || entityMatches(object));
    }

    public ArrayList<TLRPC.MessageEntity> addSpoilerEntities(MessageObject object) {
        TLRPC.Message message = object.messageOwner;
        return addSpoilerEntities(object, message != null ? message.entities : null, message != null ? message.message : null);
    }
    public ArrayList<TLRPC.MessageEntity> addSpoilerEntities(MessageObject object, ArrayList<TLRPC.MessageEntity> entities, CharSequence text) {
        ArrayList<TLRPC.MessageEntity> result = spoilerEntities(object, entities, text != null ? text.toString() : null);
        return result != null ? result : entities;
    }
    private ArrayList<TLRPC.MessageEntity> spoilerEntities(MessageObject object, ArrayList<TLRPC.MessageEntity> entities, String text) {
        if (text == null || text.isEmpty() || object.messageOwner == null || !object.shouldBlockMessage()) return null;
        CherrygramMessagesConfig config = CherrygramMessagesConfig.INSTANCE;
        ArrayList<TLRPC.MessageEntity> result = new ArrayList<>();
        if (!config.getMsgFiltersHideAllUnderSpoiler() && (!config.getMsgFiltersHideFromBlocked() || !isFromBlocked(object)) &&
            text.equals(object.messageOwner.message) && !entityMatches(object)) {
            List<int[]> ranges = new ArrayList<>(matches(object));
            if (ranges.isEmpty()) return null;
            if (entities != null) for (TLRPC.MessageEntity entity : entities) {
                if (entity instanceof TLRPC.TL_messageEntitySpoiler) ranges.add(new int[]{entity.offset, entity.offset + entity.length});
                else result.add(entity);
            }
            for (int[] range : FilterTextEngine.merge(ranges)) result.add(spoiler(range[0], range[1]));
        } else {
            boolean collapse = config.getMsgFiltersCollapseAutomatically();
            if (entities != null) for (TLRPC.MessageEntity entity : entities) {
                if (!(entity instanceof TLRPC.TL_messageEntitySpoiler) && (!collapse ||
                    (!(entity instanceof TLRPC.TL_messageEntityBlockquote) && !(entity instanceof TLRPC.TL_messageEntityPre)))) result.add(entity);
            }
            result.add(spoiler(0, text.length()));
            if (collapse) {
                TLRPC.TL_messageEntityBlockquote quote = new TLRPC.TL_messageEntityBlockquote();
                quote.offset = 0; quote.length = text.length(); quote.collapsed = true;
                result.add(quote);
            }
        }
        return result;
    }
    private TLRPC.MessageEntity spoiler(int start, int end) {
        TLRPC.TL_messageEntitySpoiler entity = new TLRPC.TL_messageEntitySpoiler();
        entity.offset = start; entity.length = end - start;
        return entity;
    }
    public String spoilerText(MessageObject object, String text) {
        ArrayList<TLRPC.MessageEntity> entities = spoilerEntities(object, null, text);
        if (entities == null) return text;
        StringBuilder result = new StringBuilder(text);
        for (TLRPC.MessageEntity entity : entities) if (entity instanceof TLRPC.TL_messageEntitySpoiler) {
            int end = Math.min(entity.offset + entity.length, text.length());
            for (int i = Math.max(entity.offset, 0); i < end; i++) result.setCharAt(i, MASK[i % MASK.length]);
        }
        return result.toString();
    }
}
