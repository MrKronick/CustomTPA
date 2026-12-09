package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.StatsManager;
import ru.mcplugins.tpa.util.MessageUtil;

public class StatsCommand implements CommandExecutor {

    private final ConfigManager config;
    private final StatsManager stats;

    public StatsCommand(ConfigManager config, StatsManager stats) {
        this.config = config;
        this.stats = stats;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        int[] values = stats.getStats(player.getUniqueId());
        MessageUtil.send(player, config.getMessage(player, "stats-header"));
        MessageUtil.send(player, config.formatReplace(player, null, "stats-format",
                "%sent%", String.valueOf(values[0]),
                "%accepted%", String.valueOf(values[1]),
                "%denied%", String.valueOf(values[2])));
        return true;
    }
}
