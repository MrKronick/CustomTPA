package ru.mcplugins.tpa.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

public final class EssentialsBridge {

    private static final String BYPASS_PERMISSION = "essentials.teleport.cooldown.bypass";

    private final Object essentials;
    private final Method getUser;
    private final Method getSettings;
    private final Method getTeleportCooldown;
    private final Method getLastTeleportTimestamp;
    private final Method setLastTeleportTimestamp;

    private EssentialsBridge(Object essentials, Method getUser, Method getSettings, Method getTeleportCooldown,
                             Method getLastTeleportTimestamp, Method setLastTeleportTimestamp) {
        this.essentials = essentials;
        this.getUser = getUser;
        this.getSettings = getSettings;
        this.getTeleportCooldown = getTeleportCooldown;
        this.getLastTeleportTimestamp = getLastTeleportTimestamp;
        this.setLastTeleportTimestamp = setLastTeleportTimestamp;
    }

    public static EssentialsBridge create(Plugin host) {
        Plugin found = Bukkit.getPluginManager().getPlugin("Essentials");
        if (found == null || !found.isEnabled()) {
            return null;
        }
        try {
            ClassLoader loader = found.getClass().getClassLoader();
            Class<?> essentialsApi = Class.forName("net.ess3.api.IEssentials", true, loader);
            Class<?> settingsApi = Class.forName("com.earth2me.essentials.ISettings", true, loader);
            Class<?> userApi = Class.forName("net.ess3.api.IUser", true, loader);

            Method getUser = essentialsApi.getMethod("getUser", Player.class);
            Method getSettings = essentialsApi.getMethod("getSettings");
            Method getTeleportCooldown = settingsApi.getMethod("getTeleportCooldown");
            Method getLast = userApi.getMethod("getLastTeleportTimestamp");
            Method setLast = userApi.getMethod("setLastTeleportTimestamp", long.class);
            return new EssentialsBridge(found, getUser, getSettings, getTeleportCooldown, getLast, setLast);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            host.getLogger().warning("EssentialsX was found, but its API is not compatible: " + e);
            return null;
        }
    }

    public long getRemainingSeconds(Player player) {
        if (player.hasPermission(BYPASS_PERMISSION)) {
            return 0L;
        }
        try {
            Object settings = getSettings.invoke(essentials);
            double cooldown = ((Number) getTeleportCooldown.invoke(settings)).doubleValue();
            if (cooldown <= 0) {
                return 0L;
            }
            Object user = getUser.invoke(essentials, player);
            if (user == null) {
                return 0L;
            }
            long last = ((Number) getLastTeleportTimestamp.invoke(user)).longValue();
            long now = System.currentTimeMillis();
            if (last <= 0 || last > now) {
                return 0L;
            }
            long remaining = last + (long) (cooldown * 1000D) - now;
            return remaining <= 0 ? 0L : (remaining + 999L) / 1000L;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0L;
        }
    }

    public void markTeleport(Player player) {
        try {
            Object user = getUser.invoke(essentials, player);
            if (user != null) {
                setLastTeleportTimestamp.invoke(user, System.currentTimeMillis());
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }
}
