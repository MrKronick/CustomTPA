package ru.mcplugins.tpa.manager;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import ru.mcplugins.tpa.platform.Platform;

public class SpawnListener implements Listener {

    private final ConfigManager config;
    private final SpawnManager spawns;
    private final Platform platform;

    public SpawnListener(ConfigManager config, SpawnManager spawns, Platform platform) {
        this.config = config;
        this.spawns = spawns;
        this.platform = platform;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!config.isSpawnOnFirstJoin() || player.hasPlayedBefore()) {
            return;
        }
        Location spawn = spawns.resolve(player.getWorld());
        if (spawn != null) {
            platform.teleport(player, spawn);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (!config.isSpawnOnRespawn() || event.isBedSpawn() || event.isAnchorSpawn()) {
            return;
        }
        Location spawn = spawns.resolve(event.getPlayer().getWorld());
        if (spawn != null) {
            event.setRespawnLocation(spawn);
        }
    }
}
