package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.TeleportService;
import ru.mcplugins.tpa.util.MessageUtil;

public class TPABackCommand implements CommandExecutor {

    private final ConfigManager config;
    private final TeleportService teleports;

    public TPABackCommand(ConfigManager config, TeleportService teleports) {
        this.config = config;
        this.teleports = teleports;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("customtpa.tpaback")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        if (!config.isTpaBackEnabled()) {
            MessageUtil.send(player, config.getMessage(player, "tpa-back-disabled"));
            return true;
        }
        teleports.back(player);
        return true;
    }
}
