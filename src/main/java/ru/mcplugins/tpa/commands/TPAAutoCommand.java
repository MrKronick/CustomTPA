package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.util.MessageUtil;

public class TPAAutoCommand implements CommandExecutor {

    private final RequestManager requests;
    private final ConfigManager config;

    public TPAAutoCommand(RequestManager requests, ConfigManager config) {
        this.requests = requests;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("tpa.auto")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        boolean current = requests.isAutoAccept(player.getUniqueId());
        requests.setAutoAccept(player.getUniqueId(), !current);
        MessageUtil.send(player, config.getMessage(player, current ? "auto-accept-off" : "auto-accept-on"));
        return true;
    }
}
