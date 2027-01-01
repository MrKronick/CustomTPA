package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.DurationParser;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.manager.RequestManager.TPARequest;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.manager.ScheduleService;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class TPALaterCommand implements CommandExecutor, TabCompleter {

    private final RequestManager requests;
    private final RequestService service;
    private final ScheduleService schedule;
    private final ConfigManager config;

    public TPALaterCommand(RequestManager requests, RequestService service, ScheduleService schedule, ConfigManager config) {
        this.requests = requests;
        this.service = service;
        this.schedule = schedule;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("tpa.accept") || !config.isLaterEnabled()) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            List<ScheduleService.Entry> entries = schedule.list(player.getUniqueId());
            if (entries.isEmpty()) {
                MessageUtil.send(player, config.getMessage(player, "later-empty"));
            }
            for (ScheduleService.Entry entry : entries) {
                MessageUtil.send(player, config.parse("<yellow>" + config.escape(entry.otherName(player.getUniqueId()))
                        + "</yellow> <gray>" + DurationParser.format(entry.secondsLeft()) + "</gray>"));
            }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("cancel")) {
            if (!schedule.cancel(player, args[1])) {
                MessageUtil.send(player, config.getMessage(player, "later-empty"));
            }
            return true;
        }
        if (args.length < 2) {
            MessageUtil.send(player, config.parse("<gray>/tpalater \\<player> \\<30s|5m|2h|1d>, /tpalater list, /tpalater cancel \\<player></gray>"));
            return true;
        }
        long seconds = DurationParser.seconds(String.join("", Arrays.copyOfRange(args, 1, args.length)));
        long max = config.getLaterMaxSeconds();
        if (seconds < 0 || seconds > max) {
            MessageUtil.send(player, config.formatReplace(player, null, "later-invalid-time", "%time%", DurationParser.format(max)));
            return true;
        }
        TPARequest request = service.findIncoming(player.getUniqueId(), args[0]);
        if (request == null) {
            MessageUtil.send(player, config.formatReplace(player, null, "request-not-found", "%player%", config.escape(args[0])));
            return true;
        }
        service.postpone(player, request, schedule, seconds);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> options = new ArrayList<>();
        if (!(sender instanceof Player player)) {
            return options;
        }
        if (args.length == 1) {
            options.add("list");
            options.add("cancel");
            for (TPARequest request : requests.getIncomingRequests(player.getUniqueId())) {
                Player other = org.bukkit.Bukkit.getPlayer(request.getSender());
                if (other != null) {
                    options.add(other.getName());
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("cancel")) {
            for (ScheduleService.Entry entry : schedule.list(player.getUniqueId())) {
                options.add(entry.otherName(player.getUniqueId()));
            }
        } else if (args.length == 2) {
            options.addAll(List.of("30s", "5m", "1h", "1d"));
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(prefix));
        return options;
    }
}
