package ru.mcplugins.tpa.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.manager.RequestManager.TPARequest;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TPAcceptCommand implements CommandExecutor, TabCompleter {

    private final RequestManager requests;
    private final ConfigManager config;
    private final RequestService service;

    public TPAcceptCommand(RequestManager requests, ConfigManager config, RequestService service) {
        this.requests = requests;
        this.config = config;
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("tpa.accept")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return true;
        }

        List<TPARequest> incoming = requests.getIncomingRequests(player.getUniqueId());
        if (incoming.isEmpty()) {
            MessageUtil.send(player, config.getMessage(player, "no-requests"));
            return true;
        }

        if (args.length == 0) {
            List<Component> names = new ArrayList<>();
            for (TPARequest request : incoming) {
                Player requester = Bukkit.getPlayer(request.getSender());
                if (requester == null) {
                    continue;
                }
                names.add(Component.text(requester.getName())
                        .clickEvent(ClickEvent.runCommand("/tpaccept " + requester.getName())));
            }
            if (names.isEmpty()) {
                MessageUtil.send(player, config.getMessage(player, "no-requests"));
                return true;
            }
            Component list = config.getMessage(player, "requests-list")
                    .append(Component.join(JoinConfiguration.commas(true), names));
            MessageUtil.send(player, config.getMessage(player, "prefix").append(list));
            return true;
        }

        TPARequest request = service.findIncoming(player.getUniqueId(), args[0]);
        if (request == null) {
            MessageUtil.send(player, config.formatReplace(player, null, "request-not-found", "%player%", config.escape(args[0])));
            return true;
        }
        service.accept(player, request);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) {
            return null;
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> completions = new ArrayList<>();
        for (TPARequest request : requests.getIncomingRequests(player.getUniqueId())) {
            Player requester = Bukkit.getPlayer(request.getSender());
            if (requester != null && requester.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                completions.add(requester.getName());
            }
        }
        return completions;
    }
}
