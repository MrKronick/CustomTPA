package ru.mcplugins.tpa.commands;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.HomeManager;
import ru.mcplugins.tpa.manager.SpawnManager;
import ru.mcplugins.tpa.manager.StoredLocation;
import ru.mcplugins.tpa.manager.TeleportService;
import ru.mcplugins.tpa.manager.WarpManager;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public final class LocationCommands {

    private static final Pattern HOME_NAME = Pattern.compile("[a-z0-9_-]{1,16}");
    private static final Pattern WARP_NAME = Pattern.compile("[a-z0-9_-]{1,24}");

    private final ConfigManager config;
    private final HomeManager homes;
    private final WarpManager warps;
    private final SpawnManager spawns;
    private final TeleportService teleports;

    private LocationCommands(ConfigManager config, HomeManager homes, WarpManager warps, SpawnManager spawns, TeleportService teleports) {
        this.config = config;
        this.homes = homes;
        this.warps = warps;
        this.spawns = spawns;
        this.teleports = teleports;
    }

    public static List<FeatureCommand> create(ConfigManager config, HomeManager homes, WarpManager warps, SpawnManager spawns, TeleportService teleports) {
        return new LocationCommands(config, homes, warps, spawns, teleports).build();
    }

    private List<FeatureCommand> build() {
        List<FeatureCommand> list = new ArrayList<>();
        if (config.isHomesEnabled()) {
            list.add(command("sethome", "Save a home at your location", "/<command> [name]", this::setHome, null));
            list.add(command("home", "Teleport to one of your homes", "/<command> [name]", this::home, this::homeNames));
            list.add(command("delhome", "Delete one of your homes", "/<command> <name>", this::delHome, this::homeNames));
            list.add(command("homes", "List your homes", "/<command>", this::listHomes, null));
        }
        if (config.isWarpsEnabled()) {
            list.add(command("setwarp", "Create or move a warp", "/<command> <name>", this::setWarp, this::warpNames));
            list.add(command("delwarp", "Delete a warp", "/<command> <name>", this::delWarp, this::warpNames));
            list.add(command("warp", "Teleport to a warp", "/<command> [name]", this::warp, this::warpNames));
            list.add(command("warps", "List the warps", "/<command>", this::listWarps, null));
        }
        if (config.isSpawnEnabled()) {
            list.add(command("setspawn", "Set the spawn point", "/<command>", this::setSpawn, null));
            list.add(command("spawn", "Teleport to the spawn point", "/<command>", this::spawn, null));
        }
        return list;
    }

    private FeatureCommand command(String name, String description, String usage, FeatureCommand.Handler handler, FeatureCommand.Completer completer) {
        String customDescription = config.getCommandSetting(name, "description");
        String customUsage = config.getCommandSetting(name, "usage");
        return new FeatureCommand(name,
                customDescription != null ? customDescription.replace('&', '§') : description,
                customUsage != null ? customUsage.replace('&', '§') : usage,
                handler, completer);
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        sender.sendMessage("Only players can use this command.");
        return null;
    }

    private boolean denied(Player player, String permission) {
        if (player.hasPermission(permission)) {
            return false;
        }
        MessageUtil.send(player, config.getMessage(player, "no-permission"));
        return true;
    }

    private boolean worldBlocked(Player player) {
        if (!player.hasPermission("customtpa.bypass.blacklist") && config.isWorldFiltered(player.getWorld().getName())) {
            MessageUtil.send(player, config.getMessage(player, "location-world-blocked"));
            return true;
        }
        return false;
    }

    private void say(Player player, String key, String... pairs) {
        MessageUtil.send(player, config.formatReplace(player, null, key, pairs));
    }

    private boolean setHome(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.sethome")) {
            return true;
        }
        String name = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "home";
        if (!HOME_NAME.matcher(name).matches()) {
            say(player, "name-invalid", "%max%", "16");
            return true;
        }
        if (worldBlocked(player)) {
            return true;
        }
        UUID id = player.getUniqueId();
        int limit = homes.limit(player);
        if (!homes.exists(id, name) && homes.count(id) >= limit) {
            say(player, "home-limit", "%limit%", String.valueOf(limit));
            return true;
        }
        homes.set(id, name, StoredLocation.of(player.getLocation()));
        say(player, "home-set", "%name%", config.escape(name));
        return true;
    }

    private boolean home(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.home")) {
            return true;
        }
        Map<String, StoredLocation> mine = homes.get(player.getUniqueId());
        if (mine.isEmpty()) {
            say(player, "homes-empty");
            return true;
        }
        String name;
        if (args.length > 0) {
            name = args[0].toLowerCase(Locale.ROOT);
        } else if (mine.containsKey("home")) {
            name = "home";
        } else if (mine.size() == 1) {
            name = mine.keySet().iterator().next();
        } else {
            sendHomeList(player, mine);
            return true;
        }
        StoredLocation stored = mine.get(name);
        if (stored == null) {
            say(player, "home-not-found", "%name%", config.escape(name));
            return true;
        }
        Location destination = stored.toLocation();
        if (destination == null) {
            say(player, "location-world-missing");
            return true;
        }
        teleports.teleportToLocation(player, destination, "home-teleported", "home", config.getHomesCooldown());
        return true;
    }

    private boolean delHome(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.sethome")) {
            return true;
        }
        if (args.length == 0) {
            say(player, "usage-delhome");
            return true;
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        if (homes.remove(player.getUniqueId(), name)) {
            say(player, "home-deleted", "%name%", config.escape(name));
        } else {
            say(player, "home-not-found", "%name%", config.escape(name));
        }
        return true;
    }

    private boolean listHomes(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.home")) {
            return true;
        }
        Map<String, StoredLocation> mine = homes.get(player.getUniqueId());
        if (mine.isEmpty()) {
            say(player, "homes-empty");
        } else {
            sendHomeList(player, mine);
        }
        return true;
    }

    private void sendHomeList(Player player, Map<String, StoredLocation> mine) {
        int limit = homes.limit(player);
        say(player, "home-list",
                "%count%", String.valueOf(mine.size()),
                "%limit%", limit == Integer.MAX_VALUE ? "∞" : String.valueOf(limit),
                "%list%", config.escape(String.join(", ", mine.keySet())));
    }

    private List<String> homeNames(CommandSender sender, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1 && sender instanceof Player player) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (String name : homes.get(player.getUniqueId()).keySet()) {
                if (name.startsWith(prefix)) {
                    result.add(name);
                }
            }
        }
        return result;
    }

    private boolean setWarp(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.warp.set")) {
            return true;
        }
        if (args.length == 0) {
            say(player, "usage-setwarp");
            return true;
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        if (!WARP_NAME.matcher(name).matches()) {
            say(player, "name-invalid", "%max%", "24");
            return true;
        }
        warps.set(name, StoredLocation.of(player.getLocation()));
        say(player, "warp-set", "%name%", config.escape(name));
        return true;
    }

    private boolean delWarp(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.warp.delete")) {
            return true;
        }
        if (args.length == 0) {
            say(player, "usage-delwarp");
            return true;
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        if (warps.remove(name)) {
            say(player, "warp-deleted", "%name%", config.escape(name));
        } else {
            say(player, "warp-not-found", "%name%", config.escape(name));
        }
        return true;
    }

    private boolean canUse(Player player, String name) {
        return !config.isPerWarpPermission() || player.hasPermission("customtpa.warp.use." + name);
    }

    private List<String> usableWarps(Player player) {
        List<String> names = new ArrayList<>();
        for (String name : warps.all().keySet()) {
            if (canUse(player, name)) {
                names.add(name);
            }
        }
        return names;
    }

    private boolean warp(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.warp")) {
            return true;
        }
        if (args.length == 0) {
            sendWarpList(player);
            return true;
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        StoredLocation stored = warps.get(name);
        if (stored == null) {
            say(player, "warp-not-found", "%name%", config.escape(name));
            return true;
        }
        if (!canUse(player, name)) {
            say(player, "warp-denied");
            return true;
        }
        Location destination = stored.toLocation();
        if (destination == null) {
            say(player, "location-world-missing");
            return true;
        }
        teleports.teleportToLocation(player, destination, "warp-teleported", "warp", config.getWarpsCooldown());
        return true;
    }

    private boolean listWarps(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.warp")) {
            return true;
        }
        sendWarpList(player);
        return true;
    }

    private void sendWarpList(Player player) {
        List<String> names = usableWarps(player);
        if (names.isEmpty()) {
            say(player, "warps-empty");
        } else {
            say(player, "warp-list", "%list%", config.escape(String.join(", ", names)));
        }
    }

    private List<String> warpNames(CommandSender sender, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1 && sender instanceof Player player) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (String name : usableWarps(player)) {
                if (name.startsWith(prefix)) {
                    result.add(name);
                }
            }
        }
        return result;
    }

    private boolean setSpawn(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.spawn.set")) {
            return true;
        }
        spawns.set(player.getLocation());
        say(player, "spawn-set");
        return true;
    }

    private boolean spawn(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || denied(player, "customtpa.spawn")) {
            return true;
        }
        Location destination = spawns.resolve(player.getWorld());
        if (destination == null) {
            say(player, "spawn-not-set");
            return true;
        }
        teleports.teleportToLocation(player, destination, "spawn-teleported", "spawn", config.getSpawnCooldown());
        return true;
    }
}
