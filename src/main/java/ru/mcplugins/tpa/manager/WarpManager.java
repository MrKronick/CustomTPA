package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public class WarpManager {

    private final TPAPlugin plugin;
    private final File file;
    private final Object lock = new Object();
    private final Map<String, StoredLocation> warps = new ConcurrentHashMap<>();

    public WarpManager(TPAPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "warps.yml");
        load();
    }

    private void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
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
                YamlFiles.save(data, file);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save warps.yml: " + e.getMessage());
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
