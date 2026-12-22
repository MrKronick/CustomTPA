package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataManager {

    private final TPAPlugin plugin;
    private final File file;
    private final Object lock = new Object();
    private final Map<UUID, Set<UUID>> favorites = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> blocked = new ConcurrentHashMap<>();
    private final Set<UUID> friendsOnly = ConcurrentHashMap.newKeySet();

    public PlayerDataManager(TPAPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "playerdata.yml");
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
            readSet(favorites, owner, data.getStringList(key + ".favorites"));
            readSet(blocked, owner, data.getStringList(key + ".blocked"));
            if (data.getBoolean(key + ".friends-only", false)) {
                friendsOnly.add(owner);
            }
        }
    }

    private static void readSet(Map<UUID, Set<UUID>> target, UUID owner, List<String> values) {
        Set<UUID> set = ConcurrentHashMap.newKeySet();
        for (String value : values) {
            try {
                set.add(UUID.fromString(value));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (!set.isEmpty()) {
            target.put(owner, set);
        }
    }

    public void save() {
        synchronized (lock) {
            Set<UUID> owners = new HashSet<>(favorites.keySet());
            owners.addAll(blocked.keySet());
            owners.addAll(friendsOnly);
            YamlConfiguration data = new YamlConfiguration();
            for (UUID owner : owners) {
                String key = owner.toString();
                writeSet(data, key + ".favorites", favorites.get(owner));
                writeSet(data, key + ".blocked", blocked.get(owner));
                if (friendsOnly.contains(owner)) {
                    data.set(key + ".friends-only", true);
                }
            }
            try {
                YamlFiles.save(data, file);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save playerdata.yml: " + e.getMessage());
            }
        }
    }

    private static void writeSet(YamlConfiguration data, String path, Set<UUID> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        List<String> list = new ArrayList<>();
        for (UUID value : values) {
            list.add(value.toString());
        }
        data.set(path, list);
    }

    public boolean isFavorite(UUID owner, UUID other) {
        Set<UUID> set = favorites.get(owner);
        return set != null && set.contains(other);
    }

    public boolean addFavorite(UUID owner, UUID other, int max) {
        Set<UUID> set = favorites.computeIfAbsent(owner, key -> ConcurrentHashMap.newKeySet());
        if (set.contains(other)) {
            return true;
        }
        if (set.size() >= max) {
            return false;
        }
        set.add(other);
        return true;
    }

    public void removeFavorite(UUID owner, UUID other) {
        Set<UUID> set = favorites.get(owner);
        if (set != null) {
            set.remove(other);
        }
    }

    public Set<UUID> getFavorites(UUID owner) {
        Set<UUID> set = favorites.get(owner);
        return set == null ? new HashSet<>() : new HashSet<>(set);
    }

    public boolean isBlocked(UUID owner, UUID other) {
        Set<UUID> set = blocked.get(owner);
        return set != null && set.contains(other);
    }

    public boolean addBlocked(UUID owner, UUID other, int max) {
        Set<UUID> set = blocked.computeIfAbsent(owner, key -> ConcurrentHashMap.newKeySet());
        if (set.contains(other)) {
            return true;
        }
        if (set.size() >= max) {
            return false;
        }
        set.add(other);
        return true;
    }

    public void removeBlocked(UUID owner, UUID other) {
        Set<UUID> set = blocked.get(owner);
        if (set != null) {
            set.remove(other);
        }
    }

    public Set<UUID> getBlocked(UUID owner) {
        Set<UUID> set = blocked.get(owner);
        return set == null ? new HashSet<>() : new HashSet<>(set);
    }

    public boolean isFriendsOnly(UUID owner) {
        return friendsOnly.contains(owner);
    }

    public boolean toggleFriendsOnly(UUID owner) {
        if (friendsOnly.remove(owner)) {
            return false;
        }
        friendsOnly.add(owner);
        return true;
    }
}
