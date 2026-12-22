package ru.mcplugins.tpa.manager;

import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.platform.Platform;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class TeleportQueue {

    private final TPAPlugin plugin;
    private final ConfigManager config;
    private final Queue<Runnable> jobs = new ConcurrentLinkedQueue<>();
    private final AtomicInteger size = new AtomicInteger();
    private double tokens;
    private Platform.Task task;

    public TeleportQueue(TPAPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void start() {
        task = plugin.getPlatform().runGlobalTimer(this::tick, 1L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        jobs.clear();
        size.set(0);
    }

    public long submit(Runnable job) {
        int rate = config.getMaxTeleportsPerSecond();
        if (rate <= 0) {
            job.run();
            return 0L;
        }
        long waiting = size.get();
        jobs.add(job);
        size.incrementAndGet();
        return waiting / rate;
    }

    public boolean isOverloaded() {
        int rate = config.getMaxTeleportsPerSecond();
        return rate > 0 && size.get() >= config.getMaxQueuedTeleports();
    }

    private void tick() {
        int rate = config.getMaxTeleportsPerSecond();
        if (rate <= 0) {
            drain(Integer.MAX_VALUE);
            return;
        }
        tokens = Math.min(Math.max(1.0, rate / 10.0), tokens + rate / 20.0);
        int allowed = (int) tokens;
        if (allowed <= 0) {
            return;
        }
        tokens -= drain(allowed);
    }

    private int drain(int limit) {
        int done = 0;
        while (done < limit) {
            Runnable job = jobs.poll();
            if (job == null) {
                break;
            }
            size.decrementAndGet();
            done++;
            try {
                job.run();
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Teleport job failed: " + e);
            }
        }
        return done;
    }
}
