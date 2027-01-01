package ru.mcplugins.tpa.manager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.manager.RequestManager.TPARequest;
import ru.mcplugins.tpa.platform.Platform;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.List;
import java.util.UUID;

public class RequestService {

    private final TPAPlugin plugin;
    private final RequestManager requests;
    private final ConfigManager config;
    private final StatsManager stats;
    private final EconomyManager economy;
    private final TeleportService teleports;
    private final Platform platform;
    private final PlayerDataManager data;

    public RequestService(TPAPlugin plugin, RequestManager requests, ConfigManager config, StatsManager stats,
                          EconomyManager economy, TeleportService teleports, Platform platform, PlayerDataManager data) {
        this.plugin = plugin;
        this.requests = requests;
        this.config = config;
        this.stats = stats;
        this.economy = economy;
        this.teleports = teleports;
        this.platform = platform;
        this.data = data;
    }

    public void send(Player player, String targetName, boolean here) {
        boolean bypassWorlds = player.hasPermission("customtpa.bypass.blacklist");
        if (!bypassWorlds && config.isWorldFiltered(player.getWorld().getName())) {
            MessageUtil.send(player, config.getMessage(player, "world-filtered-sender"));
            return;
        }

        if (teleports.blockedByCombat(player)) {
            return;
        }

        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || !target.isOnline() || !player.canSee(target)) {
            MessageUtil.send(player, config.getMessage(player, "player-offline"));
            return;
        }
        if (target.equals(player)) {
            MessageUtil.send(player, config.getMessage(player, "self-request"));
            return;
        }
        if (requests.isToggled(target.getUniqueId())) {
            MessageUtil.send(player, config.getMessage(player, "toggle-blocked"));
            return;
        }
        if (!player.hasPermission("customtpa.bypass.block")) {
            UUID senderId = player.getUniqueId();
            UUID targetId = target.getUniqueId();
            if (data.isBlocked(targetId, senderId) || (data.isFriendsOnly(targetId) && !data.isFavorite(targetId, senderId))) {
                MessageUtil.send(player, config.getMessage(player, "toggle-blocked"));
                return;
            }
        }
        if (!bypassWorlds && config.isWorldFiltered(target.getWorld().getName())) {
            MessageUtil.send(player, config.getMessage(player, "world-filtered-target"));
            return;
        }
        if (requests.getRequest(player.getUniqueId(), target.getUniqueId()) != null) {
            MessageUtil.send(player, config.getMessage(player, "already-have-request"));
            return;
        }

        int cooldown = config.getCooldown();
        if (!player.hasPermission("customtpa.bypass.cooldown") && requests.isOnCooldown(player.getUniqueId(), cooldown)) {
            long remaining = requests.getCooldownRemaining(player.getUniqueId(), cooldown);
            MessageUtil.send(player, config.formatReplace(player, null, "cooldown-active", "%seconds%", String.valueOf(remaining)));
            return;
        }
        if (!player.hasPermission("customtpa.bypass.limit") && requests.isDailyLimitReached(player.getUniqueId(), config.getDailyLimit())) {
            MessageUtil.send(player, config.getMessage(player, "daily-limit-reached"));
            return;
        }

        if (!here) {
            long wait = teleports.essentialsCooldown(player);
            if (wait > 0) {
                MessageUtil.send(player, config.formatReplace(player, null, "essentials-cooldown", "%seconds%", String.valueOf(wait)));
                return;
            }
        }

        if (requests.getActiveCount() >= config.getMaxActiveRequests()) {
            MessageUtil.send(player, config.getMessage(player, "requests-busy"));
            return;
        }

        double paid = 0D;
        double cost = here ? config.getTpaHereCost() : config.getTpaCost();
        if (cost > 0 && economy.isEnabled() && !player.hasPermission("customtpa.bypass.cost")) {
            String formatted = config.escape(economy.format(cost));
            if (!economy.has(player, cost)) {
                MessageUtil.send(player, config.formatReplace(player, null, "vault-insufficient-funds", "%cost%", formatted));
                return;
            }
            if (!economy.charge(player, cost)) {
                MessageUtil.send(player, config.getMessage(player, "vault-payment-failed"));
                return;
            }
            paid = cost;
            MessageUtil.send(player, config.formatReplace(player, null, "vault-charged", "%cost%", formatted));
        }

        TPARequest request = new TPARequest(player.getUniqueId(), target.getUniqueId(), here, paid);
        requests.addRequest(request);
        requests.setLastRequestTime(player.getUniqueId());
        requests.incrementDailyRequests(player.getUniqueId());
        stats.addSent(player.getUniqueId());
        plugin.logRequest(player.getName() + " sent a " + (here ? "TPAHERE" : "TPA") + " request to " + target.getName());

        if (config.isRequestSoundEnabled()) {
            Sound sound = config.getRequestSound();
            if (sound != null) {
                platform.runEntity(target, () -> target.playSound(target.getLocation(), sound, 1.0f, 1.0f));
            }
        }

        boolean autoAccept = requests.isAutoAccept(target.getUniqueId()) && (!here || config.isAutoAcceptHereEnabled());
        if (autoAccept) {
            if (requests.take(request.getSender(), request.getTarget()) != null) {
                plugin.logRequest(target.getName() + " auto-accepted request from " + player.getName());
                teleports.accept(player, target, here, () -> refund(request));
            }
            return;
        }

        sendSenderMessage(player, target, here);
        platform.runEntity(target, () -> {
            sendRequestMessage(target, player, here);
            if (config.isLaterEnabled()) {
                MessageUtil.send(target, config.getMessage(target, "later-button")
                        .clickEvent(ClickEvent.suggestCommand("/tpalater " + player.getName() + " ")));
            }
        });
    }

    public void accept(Player accepter, TPARequest request) {
        if (teleports.isBusy()) {
            MessageUtil.send(accepter, config.getMessage(accepter, "teleport-busy"));
            return;
        }
        Player requester = Bukkit.getPlayer(request.getSender());
        if (requester != null && requester.isOnline()) {
            long wait = teleports.essentialsCooldown(request.isHere() ? accepter : requester);
            if (wait > 0) {
                MessageUtil.send(accepter, config.formatReplace(accepter, null, "essentials-cooldown", "%seconds%", String.valueOf(wait)));
                return;
            }
        }
        Player moving = request.isHere() ? accepter : requester;
        if (moving != null && moving.equals(accepter) && teleports.blockedByCombat(accepter)) {
            return;
        }
        if (requests.take(request.getSender(), request.getTarget()) == null) {
            MessageUtil.send(accepter, config.getMessage(accepter, "request-inactive"));
            return;
        }
        Player sender = Bukkit.getPlayer(request.getSender());
        if (sender == null || !sender.isOnline()) {
            refund(request);
            MessageUtil.send(accepter, config.getMessage(accepter, "player-offline"));
            return;
        }
        plugin.logRequest(accepter.getName() + " accepted TPA from " + sender.getName());
        teleports.accept(sender, accepter, request.isHere(), () -> refund(request));
    }

    public void deny(Player denier, TPARequest request) {
        if (requests.take(request.getSender(), request.getTarget()) == null) {
            MessageUtil.send(denier, config.getMessage(denier, "request-inactive"));
            return;
        }
        Player sender = Bukkit.getPlayer(request.getSender());
        refund(request);
        stats.addDenied(denier.getUniqueId());
        MessageUtil.send(denier, config.format(denier, sender, "request-denied"));
        if (sender != null && sender.isOnline()) {
            Player notified = sender;
            platform.runEntity(notified, () -> MessageUtil.send(notified, config.format(notified, denier, "request-denied")));
        }
        plugin.logRequest(denier.getName() + " denied TPA from " + (sender != null ? sender.getName() : request.getSender()));
    }

    public boolean cancelOutgoing(Player player) {
        List<TPARequest> outgoing = requests.getOutgoingRequests(player.getUniqueId());
        boolean any = false;
        for (TPARequest request : outgoing) {
            if (requests.take(request.getSender(), request.getTarget()) == null) {
                continue;
            }
            any = true;
            refund(request);
            Player target = Bukkit.getPlayer(request.getTarget());
            if (target != null && target.isOnline()) {
                Player notified = target;
                platform.runEntity(notified, () -> MessageUtil.send(notified, config.format(notified, player, "request-cancelled")));
            }
        }
        if (any) {
            MessageUtil.send(player, config.getMessage(player, "request-cancelled"));
        }
        return any;
    }

    public void dropIncoming(Player owner, UUID senderId) {
        TPARequest request = requests.take(senderId, owner.getUniqueId());
        if (request == null) {
            return;
        }
        refund(request);
        Player sender = Bukkit.getPlayer(senderId);
        if (sender != null && sender.isOnline()) {
            platform.runEntity(sender, () -> MessageUtil.send(sender, config.format(sender, owner, "request-cancelled")));
        }
    }

    public void expire(TPARequest request) {
        refund(request);
        Player target = Bukkit.getPlayer(request.getTarget());
        Player sender = Bukkit.getPlayer(request.getSender());
        if (target != null && target.isOnline()) {
            platform.runEntity(target, () -> MessageUtil.send(target, config.format(target, sender, "request-expired")));
        }
        if (sender != null && sender.isOnline()) {
            platform.runEntity(sender, () -> MessageUtil.send(sender, config.format(sender, target, "request-expired")));
        }
    }

    public void onQuit(Player quitter) {
        UUID id = quitter.getUniqueId();
        for (TPARequest request : requests.getOutgoingRequests(id)) {
            requests.take(request.getSender(), request.getTarget());
        }
        for (TPARequest request : requests.getIncomingRequests(id)) {
            if (requests.take(request.getSender(), request.getTarget()) == null) {
                continue;
            }
            refund(request);
            Player sender = Bukkit.getPlayer(request.getSender());
            if (sender != null && sender.isOnline()) {
                platform.runEntity(sender, () -> MessageUtil.send(sender, config.format(sender, quitter, "request-cancelled")));
            }
        }
        requests.onQuit(id);
    }

    public void shutdown() {
        for (TPARequest request : requests.drainAll()) {
            refund(request);
        }
    }

    public TPARequest findIncoming(UUID target, String senderName) {
        for (TPARequest request : requests.getIncomingRequests(target)) {
            Player sender = Bukkit.getPlayer(request.getSender());
            if (sender != null && sender.getName().equalsIgnoreCase(senderName)) {
                return request;
            }
        }
        return null;
    }

    public void postpone(Player accepter, TPARequest request, ScheduleService schedule, long seconds) {
        int limit = config.getLaterLimit();
        if (schedule.count(accepter.getUniqueId()) >= limit || schedule.count(request.getSender()) >= limit) {
            MessageUtil.send(accepter, config.formatReplace(accepter, null, "later-limit", "%limit%", String.valueOf(limit)));
            return;
        }
        Player sender = Bukkit.getPlayer(request.getSender());
        if (sender == null || requests.take(request.getSender(), request.getTarget()) == null) {
            MessageUtil.send(accepter, config.getMessage(accepter, "request-inactive"));
            return;
        }
        schedule.add(sender, accepter, request.isHere(), request.getPaid(), seconds);
        sendPostponed(accepter, sender.getName(), seconds);
        platform.runEntity(sender, () -> sendPostponed(sender, accepter.getName(), seconds));
    }

    private void sendPostponed(Player viewer, String other, long seconds) {
        String text = config.getRawMessage(viewer, "later-set")
                .replace("%player%", config.escape(other))
                .replace("%time%", DurationParser.format(seconds));
        MessageUtil.send(viewer, config.getMessage(viewer, "prefix").append(config.parse(text)));
    }

    private void refund(TPARequest request) {
        refund(request.getSender(), request.getPaid());
    }

    public void refund(UUID payer, double paid) {
        if (paid <= 0 || !config.isRefundEnabled() || !economy.isEnabled()) {
            return;
        }
        if (!economy.refund(payer, paid)) {
            return;
        }
        Player sender = Bukkit.getPlayer(payer);
        if (sender != null && sender.isOnline()) {
            MessageUtil.send(sender, config.formatReplace(sender, null, "vault-refunded", "%cost%", config.escape(economy.format(paid))));
        }
    }

    private void sendSenderMessage(Player sender, Player target, boolean here) {
        MessageUtil.send(sender, config.format(sender, target, here ? "request-here-sent" : "request-sent"));
        Component prompt = config.getMessage(sender, "cancel-prompt");
        Component cancelButton = config.getMessage(sender, "cancel-button-text")
                .clickEvent(ClickEvent.runCommand("/tpcancel"))
                .hoverEvent(HoverEvent.showText(config.getMessage(sender, "cancel-hover")));
        MessageUtil.send(sender, prompt.append(cancelButton));
    }

    private void sendRequestMessage(Player receiver, Player other, boolean here) {
        Component base = config.format(receiver, other, here ? "request-here-received" : "request-received");

        Component acceptPrompt = config.getMessage(receiver, "accept-prompt");
        Component acceptButton = config.getMessage(receiver, "accept-button-text")
                .clickEvent(ClickEvent.runCommand("/tpaccept " + other.getName()))
                .hoverEvent(HoverEvent.showText(config.getMessage(receiver, "accept-hover")));

        Component denyPrompt = config.getMessage(receiver, "deny-prompt");
        Component denyButton = config.getMessage(receiver, "deny-button-text")
                .clickEvent(ClickEvent.runCommand("/tpadeny " + other.getName()))
                .hoverEvent(HoverEvent.showText(config.getMessage(receiver, "deny-hover")));

        MessageUtil.send(receiver, base);
        MessageUtil.send(receiver, acceptPrompt.append(acceptButton));
        MessageUtil.send(receiver, denyPrompt.append(denyButton));
    }
}
