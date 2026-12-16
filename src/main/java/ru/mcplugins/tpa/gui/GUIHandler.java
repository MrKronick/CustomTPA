package ru.mcplugins.tpa.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.manager.RequestManager.TPARequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class GUIHandler {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final RequestManager requests;
    private final ConfigManager config;

    public GUIHandler(RequestManager requests, ConfigManager config) {
        this.requests = requests;
        this.config = config;
    }

    public static int acceptSlot(int size) {
        return size - 9 + 2;
    }

    public static int denySlot(int size) {
        return size - 9 + 4;
    }

    public static int refreshSlot(int size) {
        return size - 9 + 6;
    }

    public static int cancelSlot(int size) {
        return size - 9 + 8;
    }

    private static int sizeFor(int count) {
        if (count > 27) {
            return 54;
        }
        if (count > 9) {
            return 45;
        }
        return 27;
    }

    private List<TPARequest> visibleRequests(Player player) {
        List<TPARequest> result = new ArrayList<>();
        for (TPARequest request : requests.getIncomingRequests(player.getUniqueId())) {
            Player sender = Bukkit.getPlayer(request.getSender());
            if (sender != null && sender.isOnline()) {
                result.add(request);
            }
        }
        return result;
    }

    public void open(Player player, UUID selected) {
        List<TPARequest> incoming = visibleRequests(player);
        int size = sizeFor(incoming.size());
        TPAMenuHolder holder = new TPAMenuHolder(size);
        holder.setSelected(selected);
        String title = legacy(config.getMessage(player, "gui-title"));
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.setInventory(inventory);
        populate(player, holder, incoming);

        Sound sound = config.getGuiOpenSound();
        if (sound != null) {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
        player.openInventory(inventory);
    }

    public void refresh(Player player, TPAMenuHolder holder) {
        List<TPARequest> incoming = visibleRequests(player);
        if (sizeFor(incoming.size()) != holder.getSize()) {
            open(player, holder.getSelected());
            return;
        }
        holder.getInventory().clear();
        populate(player, holder, incoming);
    }

    private void populate(Player player, TPAMenuHolder holder, List<TPARequest> incoming) {
        int size = holder.getSize();
        Inventory inventory = holder.getInventory();
        holder.clearSlots();

        boolean selectionValid = false;
        for (TPARequest request : incoming) {
            if (request.getSender().equals(holder.getSelected())) {
                selectionValid = true;
                break;
            }
        }
        if (!selectionValid) {
            holder.setSelected(null);
        }

        ItemStack glass = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta glassMeta = glass.getItemMeta();
        glassMeta.setDisplayName(" ");
        glass.setItemMeta(glassMeta);
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, glass);
        }
        for (int i = size - 9; i < size; i++) {
            inventory.setItem(i, glass);
        }

        int slot = 9;
        for (TPARequest request : incoming) {
            if (slot >= size - 9) {
                break;
            }
            Player sender = Bukkit.getPlayer(request.getSender());
            if (sender == null) {
                continue;
            }
            boolean selected = request.getSender().equals(holder.getSelected());

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(sender);
            String arrow = request.isHere() ? "←" : "→";
            meta.setDisplayName((selected ? "§a✔ §e" : "§e") + sender.getName() + " §7(" + arrow + ")");

            List<String> lore = new ArrayList<>();
            lore.add(legacy(config.formatReplace(player, null, "expires-in", "%seconds%", String.valueOf(requests.getSecondsLeft(request)))));
            if (selected) {
                lore.add(legacy(config.getMessage(player, "gui-selected")));
                meta.setEnchantmentGlintOverride(true);
            } else {
                lore.add(legacy(config.getMessage(player, "no-selection")));
            }
            meta.setLore(lore);
            head.setItemMeta(meta);

            inventory.setItem(slot, head);
            holder.mapSlot(slot, request.getSender());
            slot++;
        }

        inventory.setItem(acceptSlot(size), button(Material.LIME_CONCRETE, player, "accept-button-text", "gui-accept-lore"));
        inventory.setItem(denySlot(size), button(Material.RED_CONCRETE, player, "deny-button-text", "gui-deny-lore"));
        inventory.setItem(refreshSlot(size), button(Material.CLOCK, player, "refresh-button", "gui-refresh-lore"));
        if (!requests.getOutgoingRequests(player.getUniqueId()).isEmpty()) {
            inventory.setItem(cancelSlot(size), button(Material.BARRIER, player, "gui-cancel-button", "gui-cancel-lore"));
        }
    }

    private ItemStack button(Material material, Player player, String nameKey, String loreKey) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(legacy(config.getMessage(player, nameKey)));
        meta.setLore(Collections.singletonList(legacy(config.getMessage(player, loreKey))));
        item.setItemMeta(meta);
        return item;
    }

    private static String legacy(Component component) {
        return LEGACY.serialize(component);
    }
}
