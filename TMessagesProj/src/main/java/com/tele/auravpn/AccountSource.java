package com.tele.auravpn;

/**
 * Supplies accounts to the connector from encrypted storage, registering
 * whichever account is missing (WARP first, then MASQUE) on first use.
 */
public final class AccountSource {
    private final Runnable onRegistering;
    private final WarpRegistrar registrar;
    private final AccountStore store;

    public AccountSource(AccountStore store, WarpRegistrar registrar, Runnable onRegistering) {
        this.store = store;
        this.registrar = registrar;
        this.onRegistering = onRegistering;
    }

    public Accounts get() throws RegistrationException {
        Accounts accounts = this.store.readAccounts();
        if (accounts.getWarp() != null && accounts.getMasque() != null) {
            return accounts;
        }
        if (this.onRegistering != null) {
            this.onRegistering.run();
        }
        if (accounts.getWarp() == null) {
            accounts = accounts.copy(this.registrar.registerWarp(), accounts.getMasque());
        }
        if (accounts.getMasque() == null) {
            accounts = accounts.copy(accounts.getWarp(), this.registrar.registerMasque());
        }
        this.store.writeAccounts(accounts);
        return accounts;
    }

    public boolean isEmpty() {
        Accounts accounts = this.store.readAccounts();
        return accounts.getWarp() == null && accounts.getMasque() == null;
    }

    public WarpAccount warp() throws RegistrationException {
        WarpAccount warp = this.store.readAccounts().getWarp();
        if (warp != null) {
            return warp;
        }
        return get().getWarp();
    }

    public MasqueAccount masque() throws RegistrationException {
        MasqueAccount masque = this.store.readAccounts().getMasque();
        if (masque != null) {
            return masque;
        }
        return get().getMasque();
    }
}
