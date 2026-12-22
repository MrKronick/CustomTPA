package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.PlayerDataManager;
import ru.mcplugins.tpa.util.MessageUtil;

public class TPFriendsCommand implements CommandExecutor {

    private final ConfigManager config;
    private final PlayerDataManager data;

    public TPFriendsCommand(ConfigManager config, PlayerDataManager data) {
        this.config = config;
        this.data = data;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("customtpa.friends")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        boolean enabled = data.toggleFriendsOnly(player.getUniqueId());
        MessageUtil.send(player, config.getMessage(player, enabled ? "friends-on" : "friends-off"));
        return true;
    }
}
