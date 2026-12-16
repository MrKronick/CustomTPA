package ru.mcplugins.tpa.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.manager.RequestManager;

import java.util.Locale;

public class TPAExpansion extends PlaceholderExpansion {

    private final TPAPlugin plugin;
    private final RequestManager requestManager;

    public TPAExpansion(TPAPlugin plugin, RequestManager requestManager) {
        this.plugin = plugin;
        this.requestManager = requestManager;
    }

    @Override
    public String getIdentifier() {
        return "tpa";
    }

    @Override
    public String getAuthor() {
        return "MrKronick";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) {
            return "";
        }
        switch (params.toLowerCase(Locale.ROOT)) {
            case "incoming":
                return String.valueOf(requestManager.getIncomingCount(player.getUniqueId()));
            case "has_incoming":
                return requestManager.getIncomingCount(player.getUniqueId()) > 0 ? "yes" : "no";
            case "outgoing":
                return requestManager.getOutgoingRequest(player.getUniqueId()) != null ? "yes" : "no";
            case "sent":
                return String.valueOf(plugin.getStatsManager().getStats(player.getUniqueId())[0]);
            case "accepted":
                return String.valueOf(plugin.getStatsManager().getStats(player.getUniqueId())[1]);
            case "denied":
                return String.valueOf(plugin.getStatsManager().getStats(player.getUniqueId())[2]);
            default:
                return null;
        }
    }
}
