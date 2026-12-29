package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.EssentialsImport;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.ArrayList;
import java.util.List;

public class CustomTPACommand implements CommandExecutor, TabCompleter {

    private final TPAPlugin plugin;
    private final ConfigManager config;
    private final EssentialsImport essentials;

    public CustomTPACommand(TPAPlugin plugin, ConfigManager config, EssentialsImport essentials) {
        this.plugin = plugin;
        this.config = config;
        this.essentials = essentials;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("customtpa.reload")) {
            if (sender instanceof Player player) {
                MessageUtil.send(player, config.getMessage(player, "no-permission"));
            } else {
                sender.sendMessage("No permission.");
            }
            return true;
        }
        String version = plugin.getDescription().getVersion();
        if (args.length == 0) {
            if (sender instanceof Player player) {
                MessageUtil.send(player, config.getMessage(player, "prefix")
                        .append(net.kyori.adventure.text.Component.text("CustomTPA v" + version + " by MrKronick")));
            } else {
                sender.sendMessage("[TPA] CustomTPA v" + version + " by MrKronick");
            }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("import") && args[1].equalsIgnoreCase("essentials")) {
            if (!sender.hasPermission("customtpa.import")) {
                if (sender instanceof Player player) {
                    MessageUtil.send(player, config.getMessage(player, "no-permission"));
                } else {
                    sender.sendMessage("No permission.");
                }
                return true;
            }
            essentials.start(sender);
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            config.reload();
            plugin.onConfigReloaded();
            if (sender instanceof Player player) {
                MessageUtil.send(player, config.getMessage(player, "config-reloaded"));
            } else {
                sender.sendMessage("Configuration reloaded");
            }
            return true;
        }
        if (sender instanceof Player player) {
            MessageUtil.send(player, config.getMessage(player, "prefix")
                    .append(net.kyori.adventure.text.Component.text("Usage: /ctpa reload, /ctpa import essentials")));
        } else {
            sender.sendMessage("[TPA] Usage: /ctpa reload, /ctpa import essentials");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1 && sender.hasPermission("customtpa.reload") && "reload".startsWith(args[0].toLowerCase())) {
            completions.add("reload");
        }
        if (args.length == 1 && sender.hasPermission("customtpa.import") && "import".startsWith(args[0].toLowerCase())) {
            completions.add("import");
        }
        if (args.length == 2 && sender.hasPermission("customtpa.import") && args[0].equalsIgnoreCase("import")) {
            completions.add("essentials");
        }
        return completions;
    }
}
