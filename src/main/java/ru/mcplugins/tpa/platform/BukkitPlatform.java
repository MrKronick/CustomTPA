package ru.mcplugins.tpa.platform;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class BukkitPlatform implements Platform {

    private final JavaPlugin plugin;
    private final boolean asyncTeleport;

    public BukkitPlatform(JavaPlugin plugin) {
        this.plugin = plugin;
        boolean available;
        try {
            Player.class.getMethod("teleportAsync", Location.class);
            available = true;
        } catch (NoSuchMethodException e) {
            available = false;
        }
        this.asyncTeleport = available;
    }

    @Override
    public boolean isFolia() {
        return false;
    }

    @Override
    public Task runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, Math.max(0L, delayTicks), Math.max(1L, periodTicks));
        return bukkitTask::cancel;
    }

    @Override
    public Task runAsyncTimer(Runnable task, long delayTicks, long periodTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, Math.max(0L, delayTicks), Math.max(1L, periodTicks));
        return bukkitTask::cancel;
    }

    @Override
    public void runAsync(Runnable task) {
        if (!plugin.isEnabled()) {
            task.run();
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }

    @Override
    public void runEntity(Entity entity, Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
            return;
        }
        if (!plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    @Override
    public Task runEntityTimer(Entity entity, Runnable task, Runnable retired, long delayTicks, long periodTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, Math.max(0L, delayTicks), Math.max(1L, periodTicks));
        return bukkitTask::cancel;
    }

    @Override
    public <T> CompletableFuture<T> callEntity(Entity entity, Supplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        runEntity(entity, () -> {
            try {
                future.complete(supplier.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        return future;
    }

    @Override
    public CompletableFuture<Boolean> teleport(Player player, Location location) {
        if (asyncTeleport) {
            return player.teleportAsync(location);
        }
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        runEntity(player, () -> {
            try {
                future.complete(player.teleport(location));
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        return future;
    }

    @Override
    public <T> CompletableFuture<T> callLocation(Location location, Supplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        Runnable action = () -> {
            try {
                future.complete(supplier.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        };
        if (!asyncTeleport) {
            location.getChunk().load();
            action.run();
            return future;
        }
        location.getWorld().getChunkAtAsync(location.getBlockX() >> 4, location.getBlockZ() >> 4).whenComplete((chunk, error) -> {
            if (error != null) {
                future.completeExceptionally(error);
            } else if (Bukkit.isPrimaryThread()) {
                action.run();
            } else if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, action);
            }
        });
        return future;
    }
}
