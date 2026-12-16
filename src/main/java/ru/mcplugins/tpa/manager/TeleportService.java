package ru.mcplugins.tpa.manager;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.platform.Platform;
import ru.mcplugins.tpa.util.EssentialsBridge;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public class TeleportService {

    private final TPAPlugin plugin;
    private final ConfigManager config;
    private final StatsManager stats;
    private final Platform platform;
    private final Map<UUID, Location> lastLocations = new ConcurrentHashMap<>();

    public TeleportService(TPAPlugin plugin, ConfigManager config, StatsManager stats, Platform platform) {
        this.plugin = plugin;
        this.config = config;
        this.stats = stats;
        this.platform = platform;
    }

    public void forget(UUID uuid) {
        lastLocations.remove(uuid);
    }

    public long essentialsCooldown(Player player) {
        EssentialsBridge bridge = plugin.getEssentials();
        if (bridge == null || !config.isEssentialsRespectCooldown()) {
            return 0L;
        }
        return bridge.getRemainingSeconds(player);
    }

    private boolean blockedByEssentials(Player player) {
        long wait = essentialsCooldown(player);
        if (wait <= 0) {
            return false;
        }
        MessageUtil.send(player, config.formatReplace(player, null, "essentials-cooldown", "%seconds%", String.valueOf(wait)));
        return true;
    }

    private void markEssentials(Player player) {
        EssentialsBridge bridge = plugin.getEssentials();
        if (bridge == null || !config.isEssentialsUpdateCooldown()) {
            return;
        }
        platform.runEntity(player, () -> bridge.markTeleport(player));
    }

    public void accept(Player sender, Player target, boolean here) {
        Player teleporting = here ? target : sender;
        Player destination = here ? sender : target;
        UUID accepter = target.getUniqueId();

        platform.callEntity(destination, () -> new Snapshot(destination.getLocation().clone(), destination.getWorld().getName()))
                .whenComplete((snapshot, error) -> {
                    if (snapshot == null) {
                        notifyOffline(teleporting);
                        return;
                    }
                    platform.runEntity(teleporting, () -> prepare(teleporting, destination, snapshot, accepter));
                });
    }

    private void prepare(Player teleporting, Player destination, Snapshot snapshot, UUID accepter) {
        if (!teleporting.isOnline()) {
            return;
        }
        if (!teleporting.hasPermission("customtpa.bypass.blacklist")) {
            if (config.isWorldFiltered(teleporting.getWorld().getName())) {
                MessageUtil.send(teleporting, config.getMessage(teleporting, "world-filtered-sender"));
                return;
            }
            if (config.isWorldFiltered(snapshot.worldName())) {
                MessageUtil.send(teleporting, config.getMessage(teleporting, "world-filtered-target"));
                return;
            }
        }

        if (blockedByEssentials(teleporting)) {
            return;
        }

        int delay = teleporting.hasPermission("customtpa.bypass.delay") ? 0 : config.getDelay();
        MessageUtil.send(teleporting, config.formatReplace(teleporting, destination, "teleport-accepted", "%seconds%", String.valueOf(delay)));

        Supplier<CompletableFuture<Location>> destinationSupplier = () -> platform.callEntity(destination, () -> destination.getLocation().clone());
        countdown(teleporting, delay, destinationSupplier, true, () -> {
            platform.runEntity(teleporting, () -> MessageUtil.send(teleporting, config.format(teleporting, destination, "request-accepted")));
            platform.runEntity(destination, () -> MessageUtil.send(destination, config.format(destination, teleporting, "request-accepted")));
            stats.addAccepted(accepter);
        });
    }

    public void back(Player player) {
        UUID uuid = player.getUniqueId();
        Location saved = lastLocations.get(uuid);
        if (saved == null || saved.getWorld() == null) {
            lastLocations.remove(uuid);
            MessageUtil.send(player, config.getMessage(player, "tpa-back-none"));
            return;
        }
        if (!player.hasPermission("customtpa.bypass.blacklist")) {
            if (config.isWorldFiltered(player.getWorld().getName())) {
                MessageUtil.send(player, config.getMessage(player, "world-filtered-sender"));
                return;
            }
            if (config.isWorldFiltered(saved.getWorld().getName())) {
                MessageUtil.send(player, config.getMessage(player, "world-filtered-target"));
                return;
            }
        }
        if (blockedByEssentials(player)) {
            return;
        }
        int delay = player.hasPermission("customtpa.bypass.delay") ? 0 : config.getDelay();
        if (delay > 0) {
            MessageUtil.send(player, config.formatReplace(player, null, "teleport-accepted", "%seconds%", String.valueOf(delay)));
        }
        countdown(player, delay, () -> CompletableFuture.completedFuture(saved), false, () -> {
            lastLocations.remove(uuid, saved);
            MessageUtil.send(player, config.getMessage(player, "tpa-back-success"));
        });
    }

    public void force(Player admin, Player target) {
        platform.callEntity(target, () -> target.getLocation().clone()).whenComplete((location, error) -> {
            if (location == null || location.getWorld() == null) {
                notifyOffline(admin);
                return;
            }
            platform.runEntity(admin, () -> {
                Location from = admin.getLocation().clone();
                platform.teleport(admin, location).whenComplete((success, teleportError) -> {
                    if (!Boolean.TRUE.equals(success)) {
                        MessageUtil.send(admin, config.getMessage(admin, "teleport-failed"));
                        return;
                    }
                    if (config.isTpaBackEnabled()) {
                        lastLocations.put(admin.getUniqueId(), from);
                    }
                    MessageUtil.send(admin, config.getMessage(admin, "force-tpa-success"));
                    plugin.logRequest(admin.getName() + " force teleported to " + target.getName());
                    if (config.isForceNotifyEnabled()) {
                        platform.runEntity(target, () -> MessageUtil.send(target,
                                config.formatReplace(target, admin, "force-tpa-notify", "%player%", config.escape(admin.getName()))));
                    }
                });
            });
        });
    }

    private void countdown(Player teleporting, int delay, Supplier<CompletableFuture<Location>> destination, boolean remember, Runnable onSuccess) {
        if (delay <= 0) {
            finish(teleporting, destination, remember, onSuccess);
            return;
        }

        Location start = teleporting.getLocation().clone();
        Sound sound = config.getCountdownSound();
        AtomicBoolean finished = new AtomicBoolean(false);
        AtomicReference<Platform.Task> holder = new AtomicReference<>();
        int[] remaining = {delay};

        Runnable stop = () -> {
            finished.set(true);
            Platform.Task task = holder.get();
            if (task != null) {
                task.cancel();
            }
        };

        Runnable tick = () -> {
            if (finished.get()) {
                return;
            }
            if (!teleporting.isOnline()) {
                stop.run();
                return;
            }
            if (hasMoved(teleporting, start)) {
                stop.run();
                MessageUtil.send(teleporting, config.getMessage(teleporting, "teleport-moved"));
                return;
            }
            if (remaining[0] <= 0) {
                stop.run();
                finish(teleporting, destination, remember, onSuccess);
                return;
            }
            if (sound != null) {
                teleporting.playSound(teleporting.getLocation(), sound, 0.5f, 1.5f);
            }
            Component actionBar = config.formatReplace(teleporting, null, "teleport-delay", "%seconds%", String.valueOf(remaining[0]));
            MessageUtil.sendActionBar(teleporting, actionBar);
            remaining[0]--;
        };

        Platform.Task task = platform.runEntityTimer(teleporting, tick, () -> finished.set(true), 1L, 20L);
        holder.set(task);
        if (finished.get()) {
            task.cancel();
        }
    }

    private void finish(Player teleporting, Supplier<CompletableFuture<Location>> destination, boolean remember, Runnable onSuccess) {
        Location from = teleporting.getLocation().clone();
        destination.get().whenComplete((location, error) -> {
            if (location == null || location.getWorld() == null) {
                notifyOffline(teleporting);
                return;
            }
            platform.runEntity(teleporting, () -> {
                if (!teleporting.isOnline()) {
                    return;
                }
                spawnParticles(teleporting);
                platform.teleport(teleporting, location).whenComplete((success, teleportError) -> {
                    if (!Boolean.TRUE.equals(success)) {
                        MessageUtil.send(teleporting, config.getMessage(teleporting, "teleport-failed"));
                        return;
                    }
                    if (remember && config.isTpaBackEnabled()) {
                        lastLocations.put(teleporting.getUniqueId(), from);
                    }
                    markEssentials(teleporting);
                    onSuccess.run();
                });
            });
        });
    }

    private void notifyOffline(Player player) {
        MessageUtil.send(player, config.getMessage(player, "player-offline"));
    }

    private void spawnParticles(Player player) {
        if (!config.isTeleportEffectsEnabled()) {
            return;
        }
        Particle particle = config.getTeleportParticle();
        if (particle == null) {
            return;
        }
        try {
            player.getWorld().spawnParticle(particle, player.getLocation().add(0, 1, 0),
                    config.getTeleportParticleCount(), 0.5, 1.0, 0.5, 0.1);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private static boolean hasMoved(Player player, Location start) {
        Location now = player.getLocation();
        return now.getWorld() != start.getWorld()
                || now.getBlockX() != start.getBlockX()
                || now.getBlockY() != start.getBlockY()
                || now.getBlockZ() != start.getBlockZ();
    }

    private record Snapshot(Location location, String worldName) {
    }
}
