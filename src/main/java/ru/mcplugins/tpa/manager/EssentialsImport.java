package ru.mcplugins.tpa.manager;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.platform.Platform;
import ru.mcplugins.tpa.util.MessageUtil;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public class EssentialsImport {

    private final TPAPlugin plugin;
    private final Platform platform;
    private final HomeManager homes;
    private final WarpManager warps;
    private final ConfigManager config;
    private final AtomicBoolean running = new AtomicBoolean();

    public EssentialsImport(TPAPlugin plugin, Platform platform, HomeManager homes, WarpManager warps, ConfigManager config) {
        this.plugin = plugin;
        this.platform = platform;
        this.homes = homes;
        this.warps = warps;
        this.config = config;
    }

    public void start(CommandSender sender) {
        File folder = new File(plugin.getDataFolder().getAbsoluteFile().getParentFile(), "Essentials");
        if (!new File(folder, "userdata").isDirectory() && !new File(folder, "warps").isDirectory()) {
            reply(sender, "import-not-found", "EssentialsX data was not found in plugins/Essentials.", 0, 0, 0);
            return;
        }
        if (!running.compareAndSet(false, true)) {
            return;
        }
        Map<String, String> worlds = new HashMap<>();
        for (World world : Bukkit.getWorlds()) {
            worlds.put(world.getUID().toString(), world.getName());
        }
        reply(sender, "import-started", "Importing homes and warps from EssentialsX...", 0, 0, 0);
        platform.runAsync(() -> {
            try {
                run(sender, folder, worlds);
            } finally {
                running.set(false);
            }
        });
    }

    private void run(CommandSender sender, File folder, Map<String, String> worlds) {
        int addedHomes = 0;
        int addedWarps = 0;
        int skipped = 0;
        for (Map.Entry<UUID, Map<String, StoredLocation>> owner : EssentialsReader.homes(folder, worlds).entrySet()) {
            for (Map.Entry<String, StoredLocation> home : owner.getValue().entrySet()) {
                if (homes.exists(owner.getKey(), home.getKey())) {
                    skipped++;
                } else {
                    homes.set(owner.getKey(), home.getKey(), home.getValue());
                    addedHomes++;
                }
            }
        }
        for (Map.Entry<String, StoredLocation> warp : EssentialsReader.warps(folder, worlds).entrySet()) {
            if (warps.get(warp.getKey()) != null) {
                skipped++;
            } else {
                warps.set(warp.getKey(), warp.getValue());
                addedWarps++;
            }
        }
        homes.save();
        warps.save();
        String console = "Imported homes: " + addedHomes + ", warps: " + addedWarps + ", skipped: " + skipped + ".";
        plugin.getLogger().info(console);
        reply(sender, "import-done", console, addedHomes, addedWarps, skipped);
    }

    private void reply(CommandSender sender, String key, String console, int addedHomes, int addedWarps, int skipped) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("[TPA] " + console);
            return;
        }
        String text = config.getRawMessage(player, key)
                .replace("%homes%", String.valueOf(addedHomes))
                .replace("%warps%", String.valueOf(addedWarps))
                .replace("%skipped%", String.valueOf(skipped));
        platform.runEntity(player, () -> MessageUtil.send(player, config.getMessage(player, "prefix")
                .append(config.parse(text))));
    }
}
