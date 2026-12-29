package ru.mcplugins.tpa.manager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

final class TeleportTicket {

    private final UUID owner;
    private final Map<UUID, TeleportTicket> active;
    private final Runnable onFail;
    private final AtomicBoolean done = new AtomicBoolean();
    private volatile Runnable stop;

    private TeleportTicket(UUID owner, Map<UUID, TeleportTicket> active, Runnable onFail) {
        this.owner = owner;
        this.active = active;
        this.onFail = onFail;
    }

    static TeleportTicket open(UUID owner, Map<UUID, TeleportTicket> active, Runnable onFail) {
        TeleportTicket ticket = new TeleportTicket(owner, active, onFail);
        TeleportTicket previous = active.put(owner, ticket);
        if (previous != null) {
            previous.fail();
        }
        return ticket;
    }

    void onStop(Runnable action) {
        stop = action;
    }

    boolean isDone() {
        return done.get();
    }

    boolean claim() {
        if (!done.compareAndSet(false, true)) {
            return false;
        }
        active.remove(owner, this);
        Runnable action = stop;
        if (action != null) {
            try {
                action.run();
            } catch (IllegalStateException ignored) {
            }
        }
        return true;
    }

    void fail() {
        if (claim()) {
            onFail.run();
        }
    }

    void revert() {
        onFail.run();
    }
}
