package ru.mcplugins.tpa.platform;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public class FoliaPlatform implements Platform {

    private final JavaPlugin plugin;

    public FoliaPlatform(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean isFolia() {
        return true;
    }

    @Override
    public Task runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        ScheduledTask scheduled = Bukkit.getGlobalRegionScheduler()
                .runAtFixedRate(plugin, t -> task.run(), Math.max(1L, delayTicks), Math.max(1L, periodTicks));
        return scheduled::cancel;
    }

    @Override
    public Task runAsyncTimer(Runnable task, long delayTicks, long periodTicks) {
        ScheduledTask scheduled = Bukkit.getAsyncScheduler()
                .runAtFixedRate(plugin, t -> task.run(), Math.max(1L, delayTicks) * 50L, Math.max(1L, periodTicks) * 50L, TimeUnit.MILLISECONDS);
        return scheduled::cancel;
    }

    @Override
    public void runAsync(Runnable task) {
        if (!plugin.isEnabled()) {
            task.run();
            return;
        }
        Bukkit.getAsyncScheduler().runNow(plugin, t -> task.run());
    }

    @Override
    public void runEntity(Entity entity, Runnable task) {
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            task.run();
            return;
        }
        if (!plugin.isEnabled()) {
            return;
        }
        entity.getScheduler().run(plugin, t -> task.run(), null);
    }

    @Override
    public Task runEntityTimer(Entity entity, Runnable task, Runnable retired, long delayTicks, long periodTicks) {
        ScheduledTask scheduled = entity.getScheduler()
                .runAtFixedRate(plugin, t -> task.run(), retired, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
        if (scheduled == null) {
            if (retired != null) {
                retired.run();
            }
            return () -> { };
        }
        return scheduled::cancel;
    }

    @Override
    public <T> CompletableFuture<T> callEntity(Entity entity, Supplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        Runnable action = () -> {
            try {
                future.complete(supplier.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        };
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            action.run();
            return future;
        }
        ScheduledTask scheduled = entity.getScheduler().run(plugin, t -> action.run(), () -> future.complete(null));
        if (scheduled == null) {
            future.complete(null);
        }
        return future;
    }

    @Override
    public CompletableFuture<Boolean> teleport(Player player, Location location) {
        return player.teleportAsync(location);
    }

    @Override
    public <T> CompletableFuture<T> callLocation(Location location, Supplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        location.getWorld().getChunkAtAsync(location.getBlockX() >> 4, location.getBlockZ() >> 4).whenComplete((chunk, error) -> {
            if (error != null) {
                future.completeExceptionally(error);
                return;
            }
            Bukkit.getRegionScheduler().execute(plugin, location, () -> {
                try {
                    future.complete(supplier.get());
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                }
            });
        });
        return future;
    }
}
