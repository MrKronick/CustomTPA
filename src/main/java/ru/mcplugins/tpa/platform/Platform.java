package ru.mcplugins.tpa.platform;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public interface Platform {

    boolean isFolia();

    Task runGlobalTimer(Runnable task, long delayTicks, long periodTicks);

    Task runAsyncTimer(Runnable task, long delayTicks, long periodTicks);

    void runAsync(Runnable task);

    void runEntity(Entity entity, Runnable task);

    Task runEntityTimer(Entity entity, Runnable task, Runnable retired, long delayTicks, long periodTicks);

    <T> CompletableFuture<T> callEntity(Entity entity, Supplier<T> supplier);

    CompletableFuture<Boolean> teleport(Player player, Location location);

    <T> CompletableFuture<T> callLocation(Location location, Supplier<T> supplier);

    interface Task {
        void cancel();
    }
}
