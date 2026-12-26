package com.tele.auravpn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.json.JSONException;

/**
 * Walks the families (last-good family first), offering each family's
 * transports (last-good first) to the core's select until one answers.
 */
public final class Connector {
    private final AccountSource accounts;
    private final Core core;
    private final RouteMemory memory;
    private final Consumer<Family> onTrying;

    public Connector(Core core, AccountSource accounts, RouteMemory memory, Consumer<Family> onTrying) {
        this.core = core;
        this.accounts = accounts;
        this.memory = memory;
        this.onTrying = onTrying;
    }

    public Core.Selected connect(BooleanSupplier stopped) throws JSONException, CoreException, RegistrationException {
        final String lastGood = this.memory.getLastGood();
        RegistrationException registration = null;
        List<Family> families = new ArrayList<>();
        for (Family family : Family.values()) {
            families.add(family);
        }
        families.sort(Comparator.comparing((Family f) -> !(lastGood != null && lastGood.startsWith(f.name() + "|"))));
        for (Family family : families) {
            if (stopped.getAsBoolean()) {
                return null;
            }
            List<Transport> candidates;
            try {
                candidates = transports(family);
            } catch (RegistrationException e) {
                registration = e;
                this.core.log(family + ": " + e.getMessage());
                continue;
            }
            candidates.sort(Comparator.comparing((Transport t) -> !Objects.equals(t.getKey(), lastGood)));
            if (stopped.getAsBoolean()) {
                return null;
            }
            this.onTrying.accept(family);
            Core.Selected selected = this.core.select(candidates, family.getTimeoutMs(), family.getStaggerMs());
            if (selected != null) {
                this.memory.saveLastGood(selected.transport.getKey());
                return selected;
            }
        }
        if (stopped.getAsBoolean() || !this.accounts.isEmpty() || registration == null) {
            return null;
        }
        throw registration;
    }

    private List<Transport> transports(Family family) throws JSONException, RegistrationException {
        switch (family) {
            case WARP:
                return Transports.INSTANCE.warp(this.accounts.warp());
            case MASQUE_H3:
                return Transports.INSTANCE.masqueH3(this.accounts.masque());
            case MASQUE_H2:
                return Transports.INSTANCE.masqueH2(this.accounts.masque());
            default:
                throw new IllegalStateException("unknown family " + family);
        }
    }
}
