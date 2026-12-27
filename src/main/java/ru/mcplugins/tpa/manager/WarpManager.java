package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.storage.DataStore;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public class WarpManager {

    private final TPAPlugin plugin;
    private final DataStore store;
    private final Object lock = new Object();
    private final Map<String, StoredLocation> warps = new ConcurrentHashMap<>();

    public WarpManager(TPAPlugin plugin, DataStore store) {
        this.plugin = plugin;
        this.store = store;
        load();
    }

    private void load() {
        YamlConfiguration data = store.load("warps");
        for (String name : data.getKeys(false)) {
            ConfigurationSection section = data.getConfigurationSection(name);
            StoredLocation location = section == null ? null : StoredLocation.read(section);
            if (location != null) {
                warps.put(name, location);
            }
        }
    }

    public void save() {
        synchronized (lock) {
            YamlConfiguration data = new YamlConfiguration();
            for (Map.Entry<String, StoredLocation> warp : warps.entrySet()) {
                warp.getValue().write(data.createSection(warp.getKey()));
            }
            try {
                store.save("warps", data);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save warps data: " + e.getMessage());
            }
        }
    }

    public Map<String, StoredLocation> all() {
        return new TreeMap<>(warps);
    }

    public StoredLocation get(String name) {
        return warps.get(name);
    }

    public void set(String name, StoredLocation location) {
        warps.put(name, location);
    }

    public boolean remove(String name) {
        return warps.remove(name) != null;
    }
}
