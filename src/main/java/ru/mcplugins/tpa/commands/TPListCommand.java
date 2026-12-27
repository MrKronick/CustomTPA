package ru.mcplugins.tpa.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.PlayerDataManager;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.util.MessageUtil;
import ru.mcplugins.tpa.util.PlayerLookup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class TPListCommand implements CommandExecutor, TabCompleter {

    public enum Kind {
        FAVORITES, BLOCKED
    }

    private enum Action {
        ADD, REMOVE, TOGGLE
    }

    private final Kind kind;
    private final ConfigManager config;
    private final PlayerDataManager data;
    private final RequestService service;

    public TPListCommand(Kind kind, ConfigManager config, PlayerDataManager data, RequestService service) {
        this.kind = kind;
        this.config = config;
        this.data = data;
        this.service = service;
    }

    private String key(String suffix) {
        return (kind == Kind.FAVORITES ? "fav-" : "block-") + suffix;
    }

    private String permission() {
        return kind == Kind.FAVORITES ? "customtpa.favorites" : "customtpa.block";
    }

    private Set<UUID> entries(UUID owner) {
        return kind == Kind.FAVORITES ? data.getFavorites(owner) : data.getBlocked(owner);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission(permission())) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        if (args.length == 0) {
            MessageUtil.send(player, config.getMessage(player, key("usage")));
            return true;
        }
        String first = args[0].toLowerCase(Locale.ROOT);
        if (first.equals("list")) {
            list(player);
        } else if ((first.equals("add") || first.equals("remove")) && args.length > 1) {
            handle(player, args[1], first.equals("add") ? Action.ADD : Action.REMOVE);
        } else if (args.length == 1) {
            handle(player, args[0], kind == Kind.FAVORITES ? Action.TOGGLE : Action.ADD);
        } else {
            MessageUtil.send(player, config.getMessage(player, key("usage")));
        }
        return true;
    }

    private void list(Player player) {
        Set<UUID> ids = entries(player.getUniqueId());
        if (ids.isEmpty()) {
            MessageUtil.send(player, config.getMessage(player, key("empty")));
            return;
        }
        List<String> names = new ArrayList<>();
        for (UUID id : ids) {
            names.add(PlayerLookup.nameOf(id));
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        MessageUtil.send(player, config.formatReplace(player, null, key("list"), "%list%", config.escape(String.join(", ", names))));
    }

    private void handle(Player player, String name, Action action) {
        UUID target = PlayerLookup.resolve(name);
        if (target == null) {
            MessageUtil.send(player, config.getMessage(player, "player-unknown"));
            return;
        }
        UUID owner = player.getUniqueId();
        if (target.equals(owner)) {
            MessageUtil.send(player, config.getMessage(player, "list-self"));
            return;
        }
        String display = config.escape(PlayerLookup.nameOf(target));
        if (kind == Kind.FAVORITES) {
            boolean has = data.isFavorite(owner, target);
            if (action == Action.REMOVE || (action == Action.TOGGLE && has)) {
                data.removeFavorite(owner, target);
                MessageUtil.send(player, config.formatReplace(player, null, "fav-removed", "%player%", display));
            } else if (data.addFavorite(owner, target, config.getMaxFavorites())) {
                MessageUtil.send(player, config.formatReplace(player, null, "fav-added", "%player%", display));
            } else {
                MessageUtil.send(player, config.formatReplace(player, null, "fav-limit", "%limit%", String.valueOf(config.getMaxFavorites())));
            }
            return;
        }
        if (action == Action.REMOVE) {
            data.removeBlocked(owner, target);
            MessageUtil.send(player, config.formatReplace(player, null, "block-removed", "%player%", display));
        } else if (data.addBlocked(owner, target, config.getMaxBlocked())) {
            MessageUtil.send(player, config.formatReplace(player, null, "block-added", "%player%", display));
            service.dropIncoming(player, target);
        } else {
            MessageUtil.send(player, config.formatReplace(player, null, "block-limit", "%limit%", String.valueOf(config.getMaxBlocked())));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player) || !player.hasPermission(permission())) {
            return null;
        }
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (String option : new String[]{"list", "add", "remove"}) {
                if (option.startsWith(prefix)) {
                    result.add(option);
                }
            }
            addOnline(result, player, prefix);
        } else if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            if (args[0].equalsIgnoreCase("remove")) {
                for (UUID id : entries(player.getUniqueId())) {
                    String name = PlayerLookup.nameOf(id);
                    if (name.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        result.add(name);
                    }
                }
            } else if (args[0].equalsIgnoreCase("add")) {
                addOnline(result, player, prefix);
            }
        }
        return result;
    }

    private void addOnline(List<String> result, Player player, String prefix) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && player.canSee(online) && online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                result.add(online.getName());
            }
        }
    }
}
