package ru.mcplugins.tpa.manager;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.platform.Platform;
import ru.mcplugins.tpa.storage.DataStore;
import ru.mcplugins.tpa.util.MessageUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

public class ScheduleService {

    private static final String STORE = "scheduled";
    private static final String NOTICE = "notice-";
    private static final long RESTART_GRACE = 300_000L;
    private static final long JOIN_DELAY = 5_000L;

    public static final class Entry {
        private final String id;
        private final UUID sender;
        private final UUID target;
        private final String senderName;
        private final String targetName;
        private final boolean here;
        private final double paid;
        private long due;
        private long waitUntil;
        private long readyAt;

        private Entry(String id, UUID sender, UUID target, String senderName, String targetName, boolean here, double paid, long due) {
            this.id = id;
            this.sender = sender;
            this.target = target;
            this.senderName = senderName;
            this.targetName = targetName;
            this.here = here;
            this.paid = paid;
            this.due = due;
        }

        public String otherName(UUID viewer) {
            return viewer.equals(sender) ? targetName : senderName;
        }

        public long secondsLeft() {
            return Math.max(0L, (due - System.currentTimeMillis()) / 1000L);
        }

        private boolean involves(UUID player) {
            return sender.equals(player) || target.equals(player);
        }
    }

    private final TPAPlugin plugin;
    private final DataStore store;
    private final ConfigManager config;
    private final Platform platform;
    private final TeleportService teleports;
    private final PlayerDataManager data;
    private final BiConsumer<UUID, Double> refund;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Map<UUID, List<String>> notices = new LinkedHashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private Platform.Task task;

    public ScheduleService(TPAPlugin plugin, DataStore store, ConfigManager config, Platform platform,
                           TeleportService teleports, PlayerDataManager data, BiConsumer<UUID, Double> refund) {
        this.plugin = plugin;
        this.store = store;
        this.config = config;
        this.platform = platform;
        this.teleports = teleports;
        this.data = data;
        this.refund = refund;
        load();
    }

    private void load() {
        YamlConfiguration saved = store.load(STORE);
        long earliest = System.currentTimeMillis() + RESTART_GRACE;
        for (String key : saved.getKeys(false)) {
            ConfigurationSection section = saved.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            try {
                if (key.startsWith(NOTICE)) {
                    notices.put(UUID.fromString(key.substring(NOTICE.length())), new ArrayList<>(section.getStringList("lines")));
                    continue;
                }
                Entry entry = new Entry(key, UUID.fromString(section.getString("sender", "")),
                        UUID.fromString(section.getString("target", "")), section.getString("sender-name", "?"),
                        section.getString("target-name", "?"), section.getBoolean("here"), section.getDouble("paid"),
                        Math.max(section.getLong("due"), earliest));
                entries.put(key, entry);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipped a broken postponed teleport: " + key);
            }
        }
    }

    public void start() {
        task = platform.runGlobalTimer(this::tick, 20L, 20L);
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
        }
        writer.shutdown();
        try {
            if (!writer.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Postponed teleports are still being saved.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        write(snapshot());
    }

    public synchronized int count(UUID player) {
        int count = 0;
        for (Entry entry : entries.values()) {
            if (entry.involves(player)) {
                count++;
            }
        }
        return count;
    }

    public synchronized List<Entry> list(UUID player) {
        List<Entry> found = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.involves(player)) {
                found.add(entry);
            }
        }
        return found;
    }

    public synchronized void add(Player sender, Player target, boolean here, double paid, long seconds) {
        String id = UUID.randomUUID().toString();
        entries.put(id, new Entry(id, sender.getUniqueId(), target.getUniqueId(), sender.getName(), target.getName(),
                here, paid, System.currentTimeMillis() + seconds * 1000L));
        save();
    }

    public synchronized boolean cancel(Player player, String otherName) {
        for (Entry entry : list(player.getUniqueId())) {
            if (!entry.otherName(player.getUniqueId()).equalsIgnoreCase(otherName)) {
                continue;
            }
            drop(entry, "later-cancelled");
            save();
            return true;
        }
        return false;
    }

    private synchronized void tick() {
        boolean changed = false;
        long now = System.currentTimeMillis();
        for (Entry entry : new ArrayList<>(entries.values())) {
            boolean sender = Bukkit.getPlayer(entry.sender) != null;
            boolean target = Bukkit.getPlayer(entry.target) != null;
            if (entry.waitUntil == 0L) {
                if (now < entry.due) {
                    continue;
                }
                if (sender && target) {
                    changed |= run(entry);
                } else if (sender || target) {
                    entry.waitUntil = now + config.getLaterMaxSeconds() * 1000L;
                    tell(sender ? entry.sender : entry.target, "later-waiting", entry);
                } else {
                    drop(entry, "later-both-offline");
                    changed = true;
                }
            } else if (sender && target) {
                if (entry.readyAt == 0L) {
                    entry.readyAt = now + JOIN_DELAY;
                    tell(entry.sender, "later-starting", entry);
                    tell(entry.target, "later-starting", entry);
                } else if (now >= entry.readyAt) {
                    changed |= run(entry);
                }
            } else if (!sender && !target) {
                drop(entry, "later-both-offline");
                changed = true;
            } else if (now >= entry.waitUntil) {
                drop(entry, "later-cancelled");
                changed = true;
            } else {
                entry.readyAt = 0L;
            }
        }
        for (UUID id : new ArrayList<>(notices.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player == null) {
                continue;
            }
            for (String line : notices.remove(id)) {
                String[] parts = line.split(";", 2);
                if (parts.length == 2) {
                    send(player, parts[0], parts[1]);
                }
            }
            changed = true;
        }
        if (changed) {
            save();
        }
    }

    private boolean run(Entry entry) {
        Player sender = Bukkit.getPlayer(entry.sender);
        Player target = Bukkit.getPlayer(entry.target);
        if (sender == null || target == null || teleports.isBusy()) {
            return false;
        }
        if (data.isBlocked(entry.target, entry.sender)) {
            drop(entry, "later-cancelled");
            return true;
        }
        entries.remove(entry.id);
        platform.runEntity(entry.here ? target : sender,
                () -> teleports.accept(sender, target, entry.here, () -> refund.accept(entry.sender, entry.paid)));
        return true;
    }

    private void drop(Entry entry, String key) {
        entries.remove(entry.id);
        refund.accept(entry.sender, entry.paid);
        tell(entry.sender, key, entry);
        tell(entry.target, key, entry);
    }

    private void tell(UUID id, String key, Entry entry) {
        Player player = Bukkit.getPlayer(id);
        if (player != null) {
            send(player, key, entry.otherName(id));
        } else if (!key.equals("later-waiting") && !key.equals("later-starting")) {
            notices.computeIfAbsent(id, unused -> new ArrayList<>()).add(key + ";" + entry.otherName(id));
        }
    }

    private void send(Player player, String key, String name) {
        platform.runEntity(player, () -> MessageUtil.send(player,
                config.formatReplace(player, null, key, "%player%", config.escape(name))));
    }

    private synchronized YamlConfiguration snapshot() {
        YamlConfiguration out = new YamlConfiguration();
        for (Entry entry : entries.values()) {
            ConfigurationSection section = out.createSection(entry.id);
            section.set("sender", entry.sender.toString());
            section.set("target", entry.target.toString());
            section.set("sender-name", entry.senderName);
            section.set("target-name", entry.targetName);
            section.set("here", entry.here);
            section.set("paid", entry.paid);
            section.set("due", entry.due);
        }
        notices.forEach((id, lines) -> out.createSection(NOTICE + id).set("lines", new ArrayList<>(lines)));
        return out;
    }

    private void save() {
        YamlConfiguration copy = snapshot();
        if (!writer.isShutdown()) {
            writer.execute(() -> write(copy));
        }
    }

    private void write(YamlConfiguration copy) {
        try {
            store.save(STORE, copy);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save postponed teleports: " + e.getMessage());
        }
    }
}
