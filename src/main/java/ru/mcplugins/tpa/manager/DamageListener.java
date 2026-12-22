package ru.mcplugins.tpa.manager;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

public class DamageListener implements Listener {

    private final TeleportService teleports;
    private final ConfigManager config;

    public DamageListener(TeleportService teleports, ConfigManager config) {
        this.teleports = teleports;
        this.config = config;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!config.isCancelOnDamage() || event.getFinalDamage() <= 0) {
            return;
        }
        teleports.cancelOnDamage(player);
    }
}
