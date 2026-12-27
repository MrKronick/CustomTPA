package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.util.MessageUtil;

public class TPACancelCommand implements CommandExecutor {

    private final ConfigManager config;
    private final RequestService service;

    public TPACancelCommand(ConfigManager config, RequestService service) {
        this.config = config;
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("tpa.cancel")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        if (!service.cancelOutgoing(player)) {
            MessageUtil.send(player, config.getMessage(player, "no-outgoing"));
        }
        return true;
    }
}
