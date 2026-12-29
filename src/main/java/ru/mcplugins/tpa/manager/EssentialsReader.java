package ru.mcplugins.tpa.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

public final class EssentialsReader {

    private static final int HOME_LENGTH = 16;
    private static final int WARP_LENGTH = 24;

    private EssentialsReader() {
    }

    public static Map<UUID, Map<String, StoredLocation>> homes(File folder, Map<String, String> worlds) {
        Map<UUID, Map<String, StoredLocation>> result = new LinkedHashMap<>();
        for (File file : files(new File(folder, "userdata"))) {
            UUID owner;
            try {
                owner = UUID.fromString(file.getName().substring(0, file.getName().length() - 4));
            } catch (IllegalArgumentException e) {
                continue;
            }
            ConfigurationSection section = YamlConfiguration.loadConfiguration(file).getConfigurationSection("homes");
            if (section == null) {
                continue;
            }
            Map<String, StoredLocation> mine = new LinkedHashMap<>();
            for (String name : new TreeSet<>(section.getKeys(false))) {
                ConfigurationSection entry = section.getConfigurationSection(name);
                StoredLocation location = entry == null ? null : read(entry, worlds);
                if (location != null) {
                    mine.put(unique(mine, name, "home", HOME_LENGTH), location);
                }
            }
            result.put(owner, mine);
        }
        return result;
    }

    public static Map<String, StoredLocation> warps(File folder, Map<String, String> worlds) {
        Map<String, StoredLocation> result = new LinkedHashMap<>();
        for (File file : files(new File(folder, "warps"))) {
            YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
            StoredLocation location = read(data, worlds);
            if (location != null) {
                String name = data.getString("name", file.getName().substring(0, file.getName().length() - 4));
                result.put(unique(result, name, "warp", WARP_LENGTH), location);
            }
        }
        return result;
    }

    private static File[] files(File folder) {
        File[] found = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (found == null) {
            return new File[0];
        }
        Arrays.sort(found);
        return found;
    }

    private static StoredLocation read(ConfigurationSection section, Map<String, String> worlds) {
        String world = section.getString("world-name", section.getString("world"));
        if (world == null) {
            return null;
        }
        world = worlds.getOrDefault(world, world);
        return new StoredLocation(world, section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                (float) section.getDouble("yaw"), (float) section.getDouble("pitch"));
    }

    static String unique(Map<String, ?> taken, String raw, String fallback, int length) {
        String name = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        if (!name.matches(".*[a-z0-9].*")) {
            name = fallback;
        }
        if (name.length() > length) {
            name = name.substring(0, length);
        }
        String candidate = name;
        for (int i = 2; taken.containsKey(candidate); i++) {
            String suffix = "-" + i;
            candidate = name.substring(0, Math.min(name.length(), length - suffix.length())) + suffix;
        }
        return candidate;
    }
}
