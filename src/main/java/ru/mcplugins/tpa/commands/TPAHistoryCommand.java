package ru.mcplugins.tpa.commands;

import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.HistoryManager;
import ru.mcplugins.tpa.util.MessageUtil;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class TPAHistoryCommand implements CommandExecutor {

    private static final int PAGE = 8;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final HistoryManager history;
    private final ConfigManager config;

    public TPAHistoryCommand(HistoryManager history, ConfigManager config) {
        this.history = history;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("tpa.history") || !config.isHistoryEnabled()) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        List<HistoryManager.Record> records = history.get(player.getUniqueId());
        if (records.isEmpty()) {
            MessageUtil.send(player, config.getMessage(player, "history-empty"));
            return true;
        }
        int pages = (records.size() + PAGE - 1) / PAGE;
        int page = 1;
        if (args.length > 0) {
            try {
                page = Math.max(1, Math.min(pages, Integer.parseInt(args[0])));
            } catch (NumberFormatException ignored) {
                page = 1;
            }
        }
        String header = config.getRawMessage(player, "history-header")
                .replace("%page%", String.valueOf(page)).replace("%pages%", String.valueOf(pages));
        MessageUtil.send(player, config.parse(header));
        for (HistoryManager.Record record : records.subList((page - 1) * PAGE, Math.min(records.size(), page * PAGE))) {
            String line = "<dark_gray>" + DATE.format(Instant.ofEpochMilli(record.time())) + "</dark_gray> <gray>"
                    + (record.outgoing() ? "→" : "←") + "</gray> <yellow>" + config.escape(record.name()) + "</yellow>";
            MessageUtil.send(player, config.parse(line).clickEvent(ClickEvent.runCommand("/tpa " + record.name())));
        }
        return true;
    }
}
