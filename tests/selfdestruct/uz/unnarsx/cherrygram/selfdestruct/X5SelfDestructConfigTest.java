package uz.unnarsx.cherrygram.selfdestruct;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;
public final class X5SelfDestructConfigTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        UserConfig first = UserConfig.getInstance(0), second = UserConfig.getInstance(1);
        first.id = 111; first.activated = true;
        second.id = 222; second.activated = true;
        DonatesManager.INSTANCE.subscribed.add(111L);
        DonatesManager.INSTANCE.subscribed.add(222L);
        String[] types = {X5SelfDestructConfig.PHOTO, X5SelfDestructConfig.VIDEO,
            X5SelfDestructConfig.VOICE, X5SelfDestructConfig.ROUND};
        for (String type : types) check(!X5SelfDestructConfig.enabled(0, type), "default off");
        X5SelfDestructConfig.set(0, X5SelfDestructConfig.PHOTO, true);
        check(!X5SelfDestructConfig.enabled(0, types[0]), "master gate");
        X5SelfDestructConfig.set(0, X5SelfDestructConfig.MASTER, true);
        check(X5SelfDestructConfig.enabled(0, types[0]), "enabled photo");
        for (int i = 1; i < types.length; i++) check(!X5SelfDestructConfig.enabled(0, types[i]), "independent types");
        check(!X5SelfDestructConfig.enabled(1, types[0]), "accounts isolated");
        X5SelfDestructConfig.set(0, X5SelfDestructConfig.MASTER, false);
        check(X5SelfDestructConfig.selected(0, types[0]) && !X5SelfDestructConfig.enabled(0, types[0]), "retain selection");
        X5SelfDestructConfig.set(0, X5SelfDestructConfig.MASTER, true);
        DonatesManager.INSTANCE.subscribed.remove(111L);
        check(!X5SelfDestructConfig.enabled(0, types[0]), "subscription revoked");
        X5SelfDestructConfig.set(0, types[0], false);
        DonatesManager.INSTANCE.subscribed.add(111L);
        check(X5SelfDestructConfig.enabled(0, types[0]), "retain when subscription missing");
        check(!X5SelfDestructConfig.enabled(0, "unknown") && !X5SelfDestructConfig.enabled(0, X5SelfDestructConfig.MASTER), "reject non-types");
        first.id = 333; DonatesManager.INSTANCE.subscribed.add(333L);
        check(!X5SelfDestructConfig.selected(0, types[0]), "reused slot isolated");
        first.id = 111; first.activated = false;
        check(!X5SelfDestructConfig.hasAccess(0) && !X5SelfDestructConfig.selected(0, types[0]), "inactive account");
        System.out.println("X5SelfDestructConfigTest passed");
    }
}
