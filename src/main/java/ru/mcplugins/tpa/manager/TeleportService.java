package ru.mcplugins.tpa.manager;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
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
    private final TeleportQueue queue;
    private final ThemeManager theme;
    private final Map<UUID, Runnable> cancellers = new ConcurrentHashMap<>();
    private final Map<String, Long> featureCooldowns = new ConcurrentHashMap<>();

    public TeleportService(TPAPlugin plugin, ConfigManager config, StatsManager stats, Platform platform, ThemeManager theme) {
        this.plugin = plugin;
        this.config = config;
        this.stats = stats;
        this.platform = platform;
        this.theme = theme;
        this.queue = new TeleportQueue(plugin, config);
    }

    public void teleportToLocation(Player player, Location destination, String successKey, String feature, int cooldownSeconds) {
        World destinationWorld = destination.getWorld();
        if (destinationWorld == null) {
            MessageUtil.send(player, config.getMessage(player, "location-world-missing"));
            return;
        }
        if (!player.hasPermission("customtpa.bypass.blacklist")) {
            if (config.isWorldFiltered(player.getWorld().getName())) {
                MessageUtil.send(player, config.getMessage(player, "world-filtered-sender"));
                return;
            }
            if (config.isWorldFiltered(destinationWorld.getName())) {
                MessageUtil.send(player, config.getMessage(player, "world-filtered-target"));
                return;
            }
        }
        if (blockedByEssentials(player)) {
            return;
        }
        if (cooldownSeconds > 0 && !player.hasPermission("customtpa.bypass.cooldown")) {
            String key = feature + ":" + player.getUniqueId();
            long now = System.currentTimeMillis();
            Long last = featureCooldowns.get(key);
            if (last != null) {
                long remaining = last + cooldownSeconds * 1000L - now;
                if (remaining > 0) {
                    MessageUtil.send(player, config.formatReplace(player, null, "feature-cooldown", "%seconds%", String.valueOf((remaining + 999L) / 1000L)));
                    return;
                }
            }
            featureCooldowns.put(key, now);
        }
        String danger = dangerAt(destination);
        if (danger != null && !player.hasPermission("customtpa.bypass.safe")) {
            String text = config.escape(config.getRawMessage(player, "danger-" + danger));
            if (config.getSafeMode().equals("block")) {
                MessageUtil.send(player, config.formatReplace(player, null, "safe-blocked", "%danger%", text));
                return;
            }
            MessageUtil.send(player, config.formatReplace(player, null, "safe-warning", "%danger%", text));
        }
        int delay = player.hasPermission("customtpa.bypass.delay") ? 0 : config.getDelay();
        if (delay > 0) {
            MessageUtil.send(player, config.formatReplace(player, null, "teleport-starting", "%seconds%", String.valueOf(delay)));
        }
        Location target = destination.clone();
        countdown(player, delay, () -> CompletableFuture.completedFuture(target), true,
                () -> MessageUtil.send(player, config.getMessage(player, successKey)));
    }

    private String dangerAt(Location destination) {
        World world = destination.getWorld();
        if (world == null || platform.isFolia() || config.getSafeMode().equals("off")) {
            return null;
        }
        if (!world.isChunkLoaded(destination.getBlockX() >> 4, destination.getBlockZ() >> 4)) {
            return null;
        }
        return SafetyChecker.check(destination, config);
    }

    public void cancelOnDamage(Player player) {
        Runnable canceller = cancellers.get(player.getUniqueId());
        if (canceller != null) {
            canceller.run();
        }
    }

    public void start() {
        queue.start();
    }

    public void stop() {
        queue.stop();
    }

    public boolean isBusy() {
        return queue.isOverloaded();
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

        platform.callEntity(destination, () -> {
            Location location = destination.getLocation().clone();
            String danger = config.getSafeMode().equals("off") ? null : SafetyChecker.check(location, config);
            return new Snapshot(location, destination.getWorld().getName(), danger);
        }).whenComplete((snapshot, error) -> {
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

        if (snapshot.danger() != null && !teleporting.hasPermission("customtpa.bypass.safe")) {
            String text = config.escape(config.getRawMessage(teleporting, "danger-" + snapshot.danger()));
            if (config.getSafeMode().equals("block")) {
                MessageUtil.send(teleporting, config.formatReplace(teleporting, null, "safe-blocked", "%danger%", text));
                return;
            }
            MessageUtil.send(teleporting, config.formatReplace(teleporting, null, "safe-warning", "%danger%", text));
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

    private static final int STEPS_PER_SECOND = 10;

    private void countdown(Player teleporting, int delay, Supplier<CompletableFuture<Location>> destination, boolean remember, Runnable onSuccess) {
        if (delay <= 0) {
            finish(teleporting, destination, remember, onSuccess);
            return;
        }

        Location start = teleporting.getLocation().clone();
        UUID id = teleporting.getUniqueId();
        int total = delay * STEPS_PER_SECOND;
        TeleportRitual ritual = config.isRitualEnabled() ? new TeleportRitual(config, theme, teleporting, total) : null;
        Sound sound = config.getCountdownSound();
        AtomicBoolean finished = new AtomicBoolean(false);
        AtomicReference<Platform.Task> holder = new AtomicReference<>();
        int[] step = {0};

        Runnable stop = () -> {
            finished.set(true);
            cancellers.remove(id);
            if (ritual != null) {
                ritual.end();
            }
            Platform.Task task = holder.get();
            if (task != null) {
                task.cancel();
            }
        };

        cancellers.put(id, () -> {
            if (!finished.get()) {
                stop.run();
                MessageUtil.send(teleporting, config.getMessage(teleporting, "teleport-damaged"));
            }
        });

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
            step[0]++;
            int secondsLeft = Math.max(1, (int) Math.ceil((total - step[0]) / (double) STEPS_PER_SECOND));
            if (ritual != null) {
                ritual.tick(step[0], secondsLeft);
            } else if (step[0] == 1 || step[0] % STEPS_PER_SECOND == 0) {
                if (sound != null) {
                    teleporting.playSound(teleporting.getLocation(), sound, 0.5f, 1.5f);
                }
                MessageUtil.sendActionBar(teleporting, config.formatReplace(teleporting, null, "teleport-delay", "%seconds%", String.valueOf(secondsLeft)));
            }
            if (step[0] >= total) {
                stop.run();
                finish(teleporting, destination, remember, onSuccess);
            }
        };

        Platform.Task task = platform.runEntityTimer(teleporting, tick, () -> {
            finished.set(true);
            cancellers.remove(id);
            if (ritual != null) {
                ritual.end();
            }
        }, 1L, 2L);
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
            long wait = queue.submit(() -> platform.runEntity(teleporting, () -> {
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
                    platform.runEntity(teleporting, () -> TeleportRitual.arrival(config, theme, teleporting));
                    markEssentials(teleporting);
                    onSuccess.run();
                });
            }));
            if (wait >= 1) {
                MessageUtil.send(teleporting, config.formatReplace(teleporting, null, "teleport-queued", "%seconds%", String.valueOf(wait)));
            }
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

    private record Snapshot(Location location, String worldName, String danger) {
    }
}
