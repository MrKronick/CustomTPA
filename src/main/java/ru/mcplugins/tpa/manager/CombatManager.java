package ru.mcplugins.tpa.manager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CombatManager {

    private final ConfigManager config;
    private final Map<UUID, Long> until = new ConcurrentHashMap<>();

    public CombatManager(ConfigManager config) {
        this.config = config;
    }

    public boolean tag(UUID player) {
        boolean fresh = remaining(player) == 0;
        until.put(player, System.currentTimeMillis() + config.getCombatSeconds() * 1000L);
        return fresh;
    }

    public long remaining(UUID player) {
        Long end = until.get(player);
        if (end == null || !config.isCombatEnabled()) {
            return 0L;
        }
        long left = end - System.currentTimeMillis();
        if (left <= 0) {
            until.remove(player, end);
            return 0L;
        }
        return (left + 999L) / 1000L;
    }

    public void clear(UUID player) {
        until.remove(player);
    }
}
