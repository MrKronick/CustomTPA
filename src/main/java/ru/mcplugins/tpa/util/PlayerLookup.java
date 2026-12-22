package ru.mcplugins.tpa.util;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class PlayerLookup {

    private PlayerLookup() {
    }

    public static UUID resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        for (OfflinePlayer known : Bukkit.getOfflinePlayers()) {
            String knownName = known.getName();
            if (knownName != null && knownName.equalsIgnoreCase(name)) {
                return known.getUniqueId();
            }
        }
        return null;
    }

    public static String nameOf(UUID id) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            return online.getName();
        }
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name != null ? name : id.toString().substring(0, 8);
    }
}
