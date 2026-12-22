package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HomeManager {

    private static final String LIMIT_PREFIX = "customtpa.homes.limit.";

    private final TPAPlugin plugin;
    private final ConfigManager config;
    private final File file;
    private final Object lock = new Object();
    private final Map<UUID, Map<String, StoredLocation>> homes = new ConcurrentHashMap<>();

    public HomeManager(TPAPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.file = new File(plugin.getDataFolder(), "homes.yml");
        load();
    }

    private void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        for (String key : data.getKeys(false)) {
            UUID owner;
            try {
                owner = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            ConfigurationSection section = data.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            Map<String, StoredLocation> mine = new ConcurrentHashMap<>();
            for (String name : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(name);
                StoredLocation location = entry == null ? null : StoredLocation.read(entry);
                if (location != null) {
                    mine.put(name, location);
                }
            }
            if (!mine.isEmpty()) {
                homes.put(owner, mine);
            }
        }
    }

    public void save() {
        synchronized (lock) {
            YamlConfiguration data = new YamlConfiguration();
            for (Map.Entry<UUID, Map<String, StoredLocation>> owner : homes.entrySet()) {
                for (Map.Entry<String, StoredLocation> home : owner.getValue().entrySet()) {
                    home.getValue().write(data.createSection(owner.getKey() + "." + home.getKey()));
                }
            }
            try {
                YamlFiles.save(data, file);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save homes.yml: " + e.getMessage());
            }
        }
    }

    public Map<String, StoredLocation> get(UUID owner) {
        Map<String, StoredLocation> mine = homes.get(owner);
        return mine == null ? new TreeMap<>() : new TreeMap<>(mine);
    }

    public int count(UUID owner) {
        Map<String, StoredLocation> mine = homes.get(owner);
        return mine == null ? 0 : mine.size();
    }

    public boolean exists(UUID owner, String name) {
        Map<String, StoredLocation> mine = homes.get(owner);
        return mine != null && mine.containsKey(name);
    }

    public void set(UUID owner, String name, StoredLocation location) {
        homes.computeIfAbsent(owner, key -> new ConcurrentHashMap<>()).put(name, location);
    }

    public boolean remove(UUID owner, String name) {
        Map<String, StoredLocation> mine = homes.get(owner);
        return mine != null && mine.remove(name) != null;
    }

    public int limit(Player player) {
        if (player.hasPermission("customtpa.homes.unlimited")) {
            return Integer.MAX_VALUE;
        }
        int best = config.getHomesDefaultLimit();
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (!info.getValue() || !info.getPermission().startsWith(LIMIT_PREFIX)) {
                continue;
            }
            try {
                best = Math.max(best, Integer.parseInt(info.getPermission().substring(LIMIT_PREFIX.length())));
            } catch (NumberFormatException ignored) {
            }
        }
        return best;
    }
}
