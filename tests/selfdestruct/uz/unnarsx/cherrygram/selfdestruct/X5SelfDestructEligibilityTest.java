package uz.unnarsx.cherrygram.selfdestruct;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import uz.unnarsx.cherrygram.donates.DonatesManager;
public final class X5SelfDestructEligibilityTest {
    private static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
    private static MessageObject media() {
        MessageObject m = new MessageObject(); m.currentAccount = 0; m.secret = true;
        m.messageOwner = new TLRPC.Message(); m.messageOwner.media = new TLRPC.MessageMedia();
        m.messageOwner.media.ttl_seconds = 30; return m;
    }
    public static void main(String[] args) {
        MessageObject m = media();
        check(X5SelfDestructEligibility.kind(0, null) == null, "null");
        check(X5SelfDestructEligibility.kind(1, m) == null, "account mismatch");
        check(X5SelfDestructEligibility.kind(0, m) == null, "unknown type");
        m.photo = true; check(X5SelfDestructConfig.PHOTO.equals(X5SelfDestructEligibility.kind(0, m)), "photo");
        m.photo = false; m.video = true; check(X5SelfDestructConfig.VIDEO.equals(X5SelfDestructEligibility.kind(0, m)), "video");
        m.video = false; m.voice = true; check(X5SelfDestructConfig.VOICE.equals(X5SelfDestructEligibility.kind(0, m)), "voice");
        m.video = true; m.round = true; check(X5SelfDestructConfig.ROUND.equals(X5SelfDestructEligibility.kind(0, m)), "round before other flags");
        m.forceExpired = true; check(X5SelfDestructEligibility.kind(0, m) == null, "expired"); m.forceExpired = false;
        m.out = true; check(X5SelfDestructEligibility.kind(0, m) == null, "outgoing"); m.out = false;
        m.secret = false; check(X5SelfDestructEligibility.kind(0, m) == null, "ordinary media"); m.secret = true;
        m.messageOwner.media.ttl_seconds = 0; check(X5SelfDestructEligibility.kind(0, m) == null, "without TTL");
        m.messageOwner.ttl = 10; check(X5SelfDestructConfig.ROUND.equals(X5SelfDestructEligibility.kind(0, m)), "message TTL");
        UserConfig user = UserConfig.getInstance(0); user.id = 123; user.activated = true;
        DonatesManager.INSTANCE.subscribed.add(123L);
        check(!X5SelfDestructEligibility.enabled(0, m), "default disabled");
        X5SelfDestructConfig.set(0, X5SelfDestructConfig.MASTER, true);
        X5SelfDestructConfig.set(0, X5SelfDestructConfig.ROUND, true);
        check(X5SelfDestructEligibility.enabled(0, m), "gated type");
        DonatesManager.INSTANCE.subscribed.clear();
        check(!X5SelfDestructEligibility.enabled(0, m), "revoked subscription");
        System.out.println("X5SelfDestructEligibilityTest passed");
    }
}
