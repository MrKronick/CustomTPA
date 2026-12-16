package ru.mcplugins.tpa.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.TeleportService;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TPAForceCommand implements CommandExecutor, TabCompleter {

    private final ConfigManager config;
    private final TeleportService teleports;

    public TPAForceCommand(ConfigManager config, TeleportService teleports) {
        this.config = config;
        this.teleports = teleports;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("customtpa.force")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        if (!config.isForceTpaEnabled()) {
            MessageUtil.send(player, config.getMessage(player, "force-tpa-disabled"));
            return true;
        }
        if (args.length == 0) {
            MessageUtil.send(player, config.getMessage(player, "force-tpa-usage"));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !target.isOnline()) {
            MessageUtil.send(player, config.getMessage(player, "player-offline"));
            return true;
        }
        if (target.equals(player)) {
            MessageUtil.send(player, config.getMessage(player, "self-request"));
            return true;
        }
        teleports.force(player, target);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1 || !player.hasPermission("customtpa.force")) {
            return null;
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> completions = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                completions.add(online.getName());
            }
        }
        return completions;
    }
}
