package ru.mcplugins.tpa.manager;

import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.platform.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class RequestManager {

    private static final long DAY_MILLIS = 86_400_000L;

    private final TPAPlugin plugin;
    private final List<TPARequest> activeRequests = new CopyOnWriteArrayList<>();
    private final Set<UUID> toggledOff = ConcurrentHashMap.newKeySet();
    private final Set<UUID> autoAccept = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastRequestTime = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> dailyRequests = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastReset = new ConcurrentHashMap<>();
    private volatile Consumer<TPARequest> expiryHandler = request -> { };
    private Platform.Task expiryTask;
    private int sweepCounter;

    public RequestManager(TPAPlugin plugin) {
        this.plugin = plugin;
    }

    public void start(Consumer<TPARequest> handler) {
        this.expiryHandler = handler;
        this.expiryTask = plugin.getPlatform().runGlobalTimer(this::sweep, 20L, 20L);
    }

    public void stop() {
        if (expiryTask != null) {
            expiryTask.cancel();
            expiryTask = null;
        }
    }

    private void sweep() {
        long now = System.currentTimeMillis();
        long timeout = plugin.getConfigManager().getRequestTimeout() * 1000L;
        for (TPARequest request : activeRequests) {
            if (request.isExpired(now, timeout) && activeRequests.remove(request)) {
                expiryHandler.accept(request);
            }
        }
        if (++sweepCounter >= 60) {
            sweepCounter = 0;
            prune(now);
        }
    }

    private void prune(long now) {
        lastRequestTime.values().removeIf(time -> now - time > DAY_MILLIS);
        lastReset.values().removeIf(time -> now - time > DAY_MILLIS);
        dailyRequests.keySet().removeIf(uuid -> !lastReset.containsKey(uuid));
    }

    public boolean isToggled(UUID uuid) {
        return toggledOff.contains(uuid);
    }

    public void setToggled(UUID uuid, boolean toggled) {
        if (toggled) {
            toggledOff.add(uuid);
        } else {
            toggledOff.remove(uuid);
        }
    }

    public boolean isAutoAccept(UUID uuid) {
        return autoAccept.contains(uuid);
    }

    public void setAutoAccept(UUID uuid, boolean value) {
        if (value) {
            autoAccept.add(uuid);
        } else {
            autoAccept.remove(uuid);
        }
    }

    public void onQuit(UUID uuid) {
        autoAccept.remove(uuid);
    }

    public TPARequest getRequest(UUID sender, UUID target) {
        for (TPARequest request : activeRequests) {
            if (request.getSender().equals(sender) && request.getTarget().equals(target)) {
                return request;
            }
        }
        return null;
    }

    public void addRequest(TPARequest request) {
        activeRequests.add(request);
    }

    public TPARequest take(UUID sender, UUID target) {
        for (TPARequest request : activeRequests) {
            if (request.getSender().equals(sender) && request.getTarget().equals(target) && activeRequests.remove(request)) {
                return request;
            }
        }
        return null;
    }

    public List<TPARequest> getIncomingRequests(UUID target) {
        List<TPARequest> result = new ArrayList<>();
        for (TPARequest request : activeRequests) {
            if (request.getTarget().equals(target)) {
                result.add(request);
            }
        }
        return result;
    }

    public List<TPARequest> getOutgoingRequests(UUID sender) {
        List<TPARequest> result = new ArrayList<>();
        for (TPARequest request : activeRequests) {
            if (request.getSender().equals(sender)) {
                result.add(request);
            }
        }
        return result;
    }

    public int getActiveCount() {
        return activeRequests.size();
    }

    public int getIncomingCount(UUID target) {
        int count = 0;
        for (TPARequest request : activeRequests) {
            if (request.getTarget().equals(target)) {
                count++;
            }
        }
        return count;
    }

    public TPARequest getOutgoingRequest(UUID sender) {
        for (TPARequest request : activeRequests) {
            if (request.getSender().equals(sender)) {
                return request;
            }
        }
        return null;
    }

    public List<TPARequest> drainAll() {
        List<TPARequest> drained = new ArrayList<>();
        for (TPARequest request : activeRequests) {
            if (activeRequests.remove(request)) {
                drained.add(request);
            }
        }
        return drained;
    }

    public long getSecondsLeft(TPARequest request) {
        long timeout = plugin.getConfigManager().getRequestTimeout() * 1000L;
        long left = timeout - (System.currentTimeMillis() - request.getTimestamp());
        return Math.max(0L, left / 1000L);
    }

    public boolean isOnCooldown(UUID sender, int cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            return false;
        }
        Long last = lastRequestTime.get(sender);
        if (last == null) {
            return false;
        }
        return (System.currentTimeMillis() - last) < (cooldownSeconds * 1000L);
    }

    public long getCooldownRemaining(UUID sender, int cooldownSeconds) {
        Long last = lastRequestTime.get(sender);
        if (last == null) {
            return 0L;
        }
        long remaining = (cooldownSeconds * 1000L) - (System.currentTimeMillis() - last);
        return Math.max(0L, (remaining + 999L) / 1000L);
    }

    public void setLastRequestTime(UUID sender) {
        lastRequestTime.put(sender, System.currentTimeMillis());
    }

    public boolean isDailyLimitReached(UUID sender, int limit) {
        if (limit <= 0) {
            return false;
        }
        long now = System.currentTimeMillis();
        Long start = lastReset.get(sender);
        if (start == null || now - start > DAY_MILLIS) {
            lastReset.put(sender, now);
            dailyRequests.remove(sender);
            return false;
        }
        return dailyRequests.getOrDefault(sender, 0) >= limit;
    }

    public void incrementDailyRequests(UUID sender) {
        dailyRequests.merge(sender, 1, Integer::sum);
    }

    public static class TPARequest {
        private final UUID sender;
        private final UUID target;
        private final boolean here;
        private final double paid;
        private final long timestamp;

        public TPARequest(UUID sender, UUID target, boolean here, double paid) {
            this.sender = sender;
            this.target = target;
            this.here = here;
            this.paid = paid;
            this.timestamp = System.currentTimeMillis();
        }

        public UUID getSender() {
            return sender;
        }

        public UUID getTarget() {
            return target;
        }

        public boolean isHere() {
            return here;
        }

        public double getPaid() {
            return paid;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public boolean isExpired(long now, long timeoutMillis) {
            return now - timestamp > timeoutMillis;
        }
    }
}
