package org.telegram.messenger;
public final class UserConfig {
    public static final UserConfig[] USERS = {new UserConfig(), new UserConfig()};
    public long id;
    public boolean activated;
    public static UserConfig getInstance(int account) { return USERS[account]; }
    public long getClientUserId() { return id; }
    public boolean isClientActivated() { return activated; }
}
