package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.storage.DataStore;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class StatsManager {

    private static final int SENT = 0;
    private static final int ACCEPTED = 1;
    private static final int DENIED = 2;

    private final TPAPlugin plugin;
    private final Map<UUID, AtomicIntegerArray> stats = new ConcurrentHashMap<>();
    private final DataStore store;
    private final Object lock = new Object();

    public StatsManager(TPAPlugin plugin, DataStore store) {
        this.plugin = plugin;
        this.store = store;
        load();
    }

    private void load() {
        YamlConfiguration data = store.load("stats");
        for (String key : data.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                AtomicIntegerArray values = new AtomicIntegerArray(3);
                values.set(SENT, data.getInt(key + ".sent", 0));
                values.set(ACCEPTED, data.getInt(key + ".accepted", 0));
                values.set(DENIED, data.getInt(key + ".denied", 0));
                stats.put(uuid, values);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void save() {
        synchronized (lock) {
            YamlConfiguration data = new YamlConfiguration();
            for (Map.Entry<UUID, AtomicIntegerArray> entry : stats.entrySet()) {
                String key = entry.getKey().toString();
                AtomicIntegerArray values = entry.getValue();
                data.set(key + ".sent", values.get(SENT));
                data.set(key + ".accepted", values.get(ACCEPTED));
                data.set(key + ".denied", values.get(DENIED));
            }
            try {
                store.save("stats", data);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save stats data: " + e.getMessage());
            }
        }
    }

    private AtomicIntegerArray entry(UUID uuid) {
        return stats.computeIfAbsent(uuid, key -> new AtomicIntegerArray(3));
    }

    public void addSent(UUID uuid) {
        entry(uuid).incrementAndGet(SENT);
    }

    public void addAccepted(UUID uuid) {
        entry(uuid).incrementAndGet(ACCEPTED);
    }

    public void addDenied(UUID uuid) {
        entry(uuid).incrementAndGet(DENIED);
    }

    public int[] getStats(UUID uuid) {
        AtomicIntegerArray values = stats.get(uuid);
        if (values == null) {
            return new int[3];
        }
        return new int[]{values.get(SENT), values.get(ACCEPTED), values.get(DENIED)};
    }
}
