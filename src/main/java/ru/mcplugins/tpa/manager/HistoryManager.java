package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.storage.DataStore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HistoryManager {

    public record Record(long time, String name, boolean outgoing) {
    }

    private static final String STORE = "history";

    private final TPAPlugin plugin;
    private final DataStore store;
    private final ConfigManager config;
    private final Map<UUID, List<Record>> records = new HashMap<>();
    private boolean dirty;

    public HistoryManager(TPAPlugin plugin, DataStore store, ConfigManager config) {
        this.plugin = plugin;
        this.store = store;
        this.config = config;
        load();
    }

    private void load() {
        YamlConfiguration saved = store.load(STORE);
        for (String key : saved.getKeys(false)) {
            ConfigurationSection section = saved.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            List<Record> list = new ArrayList<>();
            try {
                for (String line : section.getStringList("list")) {
                    String[] parts = line.split(";", 3);
                    if (parts.length == 3) {
                        list.add(new Record(Long.parseLong(parts[0]), parts[2], parts[1].equals("out")));
                    }
                }
                records.put(UUID.fromString(key), list);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipped a broken history entry: " + key);
            }
        }
    }

    public synchronized void add(Player moved, Player destination) {
        if (!config.isHistoryEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        push(moved.getUniqueId(), new Record(now, destination.getName(), true));
        push(destination.getUniqueId(), new Record(now, moved.getName(), false));
    }

    private void push(UUID owner, Record record) {
        List<Record> list = records.computeIfAbsent(owner, unused -> new ArrayList<>());
        list.add(0, record);
        while (list.size() > config.getHistoryLimit()) {
            list.remove(list.size() - 1);
        }
        dirty = true;
    }

    public synchronized List<Record> get(UUID owner) {
        return new ArrayList<>(records.getOrDefault(owner, List.of()));
    }

    public synchronized void save() {
        if (!dirty) {
            return;
        }
        YamlConfiguration out = new YamlConfiguration();
        records.forEach((id, list) -> {
            List<String> lines = new ArrayList<>();
            for (Record record : list) {
                lines.add(record.time() + ";" + (record.outgoing() ? "out" : "in") + ";" + record.name());
            }
            out.createSection(id.toString()).set("list", lines);
        });
        try {
            store.save(STORE, out);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save history data: " + e.getMessage());
        }
    }
}
