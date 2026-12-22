package uz.unnarsx.cherrygram.selfdestruct;

import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

/** Classifies candidate media only; it does not imply a completed or supported action path. */
public final class X5SelfDestructEligibility {
    private X5SelfDestructEligibility() {}

    public static String kind(int account, MessageObject message) {
        if (message == null || message.currentAccount != account || message.messageOwner == null
                || message.isOut() || message.forceExpired || !message.isSecretMedia()) return null;
        TLRPC.Message owner = message.messageOwner;
        if (owner.media == null || (owner.ttl <= 0 && owner.media.ttl_seconds <= 0)) return null;
        if (message.isRoundVideo()) return X5SelfDestructConfig.ROUND;
        if (message.isVoice()) return X5SelfDestructConfig.VOICE;
        if (message.isVideo()) return X5SelfDestructConfig.VIDEO;
        if (message.isPhoto()) return X5SelfDestructConfig.PHOTO;
        return null;
    }

    public static boolean enabled(int account, MessageObject message) {
        String kind = kind(account, message);
        return kind != null && X5SelfDestructConfig.enabled(account, kind);
    }
}
