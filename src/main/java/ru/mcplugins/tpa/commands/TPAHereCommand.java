package ru.mcplugins.tpa.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TPAHereCommand implements CommandExecutor, TabCompleter {

    private final ConfigManager config;
    private final RequestService service;

    public TPAHereCommand(ConfigManager config, RequestService service) {
        this.config = config;
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("tpa.tpahere")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        if (args.length == 0) {
            MessageUtil.send(player, config.getMessage(player, "tpahere-usage"));
            return true;
        }
        service.send(player, args[0], true);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) {
            return null;
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> completions = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && player.canSee(online) && online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                completions.add(online.getName());
            }
        }
        return completions;
    }
}
