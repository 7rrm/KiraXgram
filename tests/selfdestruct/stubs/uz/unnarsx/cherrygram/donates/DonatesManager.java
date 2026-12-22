package uz.unnarsx.cherrygram.donates;
import java.util.HashSet;
import java.util.Set;
public final class DonatesManager {
    public static final DonatesManager INSTANCE = new DonatesManager();
    public final Set<Long> subscribed = new HashSet<>();
    public boolean didUserDonateForMarketplace(long id) { return subscribed.contains(id); }
}
