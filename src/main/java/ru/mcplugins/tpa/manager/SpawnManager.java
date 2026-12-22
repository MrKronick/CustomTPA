package ru.mcplugins.tpa.manager;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SpawnManager {

    private final TPAPlugin plugin;
    private final ConfigManager config;
    private final File file;
    private final Object lock = new Object();
    private final Map<String, StoredLocation> worlds = new ConcurrentHashMap<>();
    private volatile StoredLocation global;

    public SpawnManager(TPAPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.file = new File(plugin.getDataFolder(), "spawn.yml");
        load();
    }

    private void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection globalSection = data.getConfigurationSection("global");
        if (globalSection != null) {
            global = StoredLocation.read(globalSection);
        }
        ConfigurationSection worldSection = data.getConfigurationSection("worlds");
        if (worldSection != null) {
            for (String name : worldSection.getKeys(false)) {
                ConfigurationSection section = worldSection.getConfigurationSection(name);
                StoredLocation location = section == null ? null : StoredLocation.read(section);
                if (location != null) {
                    worlds.put(name, location);
                }
            }
        }
    }

    public void save() {
        synchronized (lock) {
            YamlConfiguration data = new YamlConfiguration();
            StoredLocation currentGlobal = global;
            if (currentGlobal != null) {
                currentGlobal.write(data.createSection("global"));
            }
            for (Map.Entry<String, StoredLocation> entry : worlds.entrySet()) {
                entry.getValue().write(data.createSection("worlds." + entry.getKey()));
            }
            try {
                YamlFiles.save(data, file);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save spawn.yml: " + e.getMessage());
            }
        }
    }

    public void set(Location location) {
        StoredLocation stored = StoredLocation.of(location);
        if (config.isSpawnPerWorld()) {
            worlds.put(location.getWorld().getName(), stored);
        } else {
            global = stored;
        }
    }

    public Location resolve(World world) {
        StoredLocation stored = null;
        if (config.isSpawnPerWorld()) {
            stored = worlds.get(world.getName());
        }
        if (stored == null) {
            stored = global;
        }
        return stored == null ? null : stored.toLocation();
    }
}
