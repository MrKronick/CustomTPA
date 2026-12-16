package ru.mcplugins.tpa.platform;

import org.bukkit.plugin.java.JavaPlugin;

public final class Platforms {

    private Platforms() {
    }

    public static Platform detect(JavaPlugin plugin) {
        if (isFolia()) {
            try {
                Object instance = Class.forName("ru.mcplugins.tpa.platform.FoliaPlatform")
                        .getConstructor(JavaPlugin.class)
                        .newInstance(plugin);
                return (Platform) instance;
            } catch (ReflectiveOperationException | LinkageError e) {
                plugin.getLogger().warning("Folia scheduler could not be initialised, falling back: " + e.getMessage());
            }
        }
        return new BukkitPlatform(plugin);
    }

    private static boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
