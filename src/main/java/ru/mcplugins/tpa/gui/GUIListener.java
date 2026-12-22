package ru.mcplugins.tpa.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.PlayerDataManager;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.manager.RequestManager.TPARequest;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.util.MessageUtil;
import ru.mcplugins.tpa.util.PlayerLookup;

import java.util.UUID;

public class GUIListener implements Listener {

    private final RequestManager requests;
    private final RequestService service;
    private final ConfigManager config;
    private final GUIHandler gui;
    private final PlayerDataManager data;

    public GUIListener(RequestManager requests, RequestService service, ConfigManager config, GUIHandler gui, PlayerDataManager data) {
        this.requests = requests;
        this.service = service;
        this.config = config;
        this.gui = gui;
        this.data = data;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof TPAMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof TPAMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getInventory()) {
            return;
        }

        int slot = event.getSlot();
        int size = holder.getSize();

        UUID clickedSender = holder.senderAt(slot);
        if (clickedSender != null) {
            if (event.getClick().isRightClick()) {
                toggleFavorite(player, clickedSender);
            } else {
                holder.setSelected(clickedSender);
            }
            gui.refresh(player, holder);
            return;
        }

        if (slot == GUIHandler.acceptSlot(size)) {
            handleAccept(player, holder);
        } else if (slot == GUIHandler.denySlot(size)) {
            handleDeny(player, holder);
        } else if (slot == GUIHandler.refreshSlot(size)) {
            gui.refresh(player, holder);
        } else if (slot == GUIHandler.cancelSlot(size)) {
            handleCancel(player, holder);
        }
    }

    private void toggleFavorite(Player player, UUID other) {
        UUID owner = player.getUniqueId();
        String name = config.escape(PlayerLookup.nameOf(other));
        if (data.isFavorite(owner, other)) {
            data.removeFavorite(owner, other);
            MessageUtil.send(player, config.formatReplace(player, null, "fav-removed", "%player%", name));
        } else if (data.addFavorite(owner, other, config.getMaxFavorites())) {
            MessageUtil.send(player, config.formatReplace(player, null, "fav-added", "%player%", name));
        } else {
            MessageUtil.send(player, config.formatReplace(player, null, "fav-limit", "%limit%", String.valueOf(config.getMaxFavorites())));
        }
    }

    private TPARequest selectedRequest(Player player, TPAMenuHolder holder) {
        UUID senderId = holder.getSelected();
        if (senderId == null) {
            MessageUtil.send(player, config.getMessage(player, "no-selection"));
            return null;
        }
        TPARequest request = requests.getRequest(senderId, player.getUniqueId());
        if (request == null) {
            MessageUtil.send(player, config.getMessage(player, "request-inactive"));
            holder.setSelected(null);
            gui.refresh(player, holder);
            return null;
        }
        return request;
    }

    private void handleAccept(Player player, TPAMenuHolder holder) {
        if (!player.hasPermission("tpa.accept")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return;
        }
        TPARequest request = selectedRequest(player, holder);
        if (request == null) {
            return;
        }
        player.closeInventory();
        service.accept(player, request);
    }

    private void handleDeny(Player player, TPAMenuHolder holder) {
        if (!player.hasPermission("tpa.deny")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return;
        }
        TPARequest request = selectedRequest(player, holder);
        if (request == null) {
            return;
        }
        service.deny(player, request);
        holder.setSelected(null);
        gui.refresh(player, holder);
    }

    private void handleCancel(Player player, TPAMenuHolder holder) {
        if (!player.hasPermission("tpa.cancel")) {
            MessageUtil.send(player, config.getMessage(player, "no-permission"));
            return;
        }
        if (!service.cancelOutgoing(player)) {
            MessageUtil.send(player, config.getMessage(player, "no-outgoing"));
        }
        gui.refresh(player, holder);
    }
}
