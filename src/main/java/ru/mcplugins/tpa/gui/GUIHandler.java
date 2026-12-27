package ru.mcplugins.tpa.gui;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.PlayerDataManager;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.manager.RequestManager.TPARequest;
import ru.mcplugins.tpa.manager.SafetyChecker;
import ru.mcplugins.tpa.manager.ThemeManager;
import ru.mcplugins.tpa.platform.Platform;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class GUIHandler {

    private final RequestManager requests;
    private final ConfigManager config;
    private final Platform platform;
    private final PlayerDataManager data;
    private final ThemeManager theme;

    public GUIHandler(RequestManager requests, ConfigManager config, Platform platform, PlayerDataManager data, ThemeManager theme) {
        this.requests = requests;
        this.config = config;
        this.platform = platform;
        this.data = data;
        this.theme = theme;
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
        UUID owner = player.getUniqueId();
        result.sort((a, b) -> {
            boolean fa = data.isFavorite(owner, a.getSender());
            boolean fb = data.isFavorite(owner, b.getSender());
            if (fa != fb) {
                return fa ? -1 : 1;
            }
            return Long.compare(a.getTimestamp(), b.getTimestamp());
        });
        return result;
    }

    private CompletableFuture<Map<UUID, Info>> gather(List<TPARequest> list) {
        Map<UUID, Info> infos = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (TPARequest request : list) {
            Player sender = Bukkit.getPlayer(request.getSender());
            if (sender == null) {
                continue;
            }
            boolean here = request.isHere();
            futures.add(platform.callEntity(sender, () -> collect(sender, here))
                    .exceptionally(error -> null)
                    .thenAccept(info -> {
                        if (info != null) {
                            infos.put(request.getSender(), info);
                        }
                    }));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).thenApply(done -> infos);
    }

    private Info collect(Player sender, boolean here) {
        Location location = sender.getLocation();
        World world = location.getWorld();
        String environment = "other";
        String biome = "?";
        if (world != null) {
            switch (world.getEnvironment()) {
                case NORMAL -> environment = "overworld";
                case NETHER -> environment = "nether";
                case THE_END -> environment = "end";
                default -> environment = "other";
            }
            try {
                biome = pretty(location.getBlock().getBiome().getKey().getKey());
            } catch (RuntimeException ignored) {
            }
        }
        String danger = null;
        if (here && !config.getSafeMode().equals("off")) {
            danger = SafetyChecker.check(location, config);
        }
        return new Info(environment, biome, location.getBlockY(), (int) Math.ceil(sender.getHealth()), danger);
    }

    private static String pretty(String key) {
        StringBuilder builder = new StringBuilder();
        for (String part : key.split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
        }
        return builder.toString();
    }

    public void open(Player player, UUID selected) {
        List<TPARequest> incoming = visibleRequests(player);
        gather(incoming).thenAccept(infos -> platform.runEntity(player, () -> show(player, selected, incoming, infos)));
    }

    public void refresh(Player player, TPAMenuHolder holder) {
        List<TPARequest> incoming = visibleRequests(player);
        gather(incoming).thenAccept(infos -> platform.runEntity(player, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (sizeFor(incoming.size()) != holder.getSize()) {
                show(player, holder.getSelected(), incoming, infos);
                return;
            }
            holder.getInventory().clear();
            populate(player, holder, incoming, infos);
        }));
    }

    private void show(Player player, UUID selected, List<TPARequest> incoming, Map<UUID, Info> infos) {
        if (!player.isOnline()) {
            return;
        }
        int size = sizeFor(incoming.size());
        TPAMenuHolder holder = new TPAMenuHolder(size);
        holder.setSelected(selected);
        String title = theme.title(config.getMessage(player, "gui-title"));
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.setInventory(inventory);
        populate(player, holder, incoming, infos);

        Sound sound = config.getGuiOpenSound();
        if (sound != null) {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
        player.openInventory(inventory);
    }

    private void populate(Player player, TPAMenuHolder holder, List<TPARequest> incoming, Map<UUID, Info> infos) {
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

        ItemStack frameMain = frame(theme.frameMain());
        ItemStack frameAlt = frame(theme.frameAlt());
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, i % 2 == 0 ? frameMain : frameAlt);
        }
        for (int i = size - 9; i < size; i++) {
            inventory.setItem(i, (i - (size - 9)) % 2 == 0 ? frameMain : frameAlt);
        }

        boolean winter = theme.isWinter();
        UUID owner = player.getUniqueId();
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
            boolean favorite = data.isFavorite(owner, request.getSender());

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(sender);
            String arrow = request.isHere() ? "←" : "→";
            String base = winter ? "§b" : "§e";
            meta.setDisplayName((favorite ? "§6★ " : "") + (selected ? "§a✔ " + base : base) + sender.getName() + " §7(" + arrow + ")");

            List<String> lore = new ArrayList<>();
            lore.add(theme.legacy(config.formatReplace(player, null, "expires-in", "%seconds%", String.valueOf(requests.getSecondsLeft(request)))));
            Info info = infos.get(request.getSender());
            if (info != null) {
                lore.add(theme.legacy(config.formatReplace(player, null, "gui-info-world", "%world%", config.escape(config.getRawMessage(player, "env-" + info.environment())))));
                lore.add(theme.legacy(config.formatReplace(player, null, "gui-info-biome", "%biome%", config.escape(info.biome()))));
                lore.add(theme.legacy(config.formatReplace(player, null, "gui-info-height", "%y%", String.valueOf(info.height()))));
                lore.add(theme.legacy(config.formatReplace(player, null, "gui-info-health", "%health%", String.valueOf(info.health()))));
                if (info.danger() != null) {
                    lore.add(theme.legacy(config.formatReplace(player, null, "gui-info-danger", "%danger%", config.escape(config.getRawMessage(player, "danger-" + info.danger())))));
                }
            }
            lore.add(theme.legacy(config.getMessage(player, favorite ? "gui-favorite-remove" : "gui-favorite-add")));
            if (selected) {
                lore.add(theme.legacy(config.getMessage(player, "gui-selected")));
                meta.setEnchantmentGlintOverride(true);
            } else {
                lore.add(theme.legacy(config.getMessage(player, "no-selection")));
            }
            meta.setLore(lore);
            head.setItemMeta(meta);

            inventory.setItem(slot, head);
            holder.mapSlot(slot, request.getSender());
            slot++;
        }

        inventory.setItem(acceptSlot(size), button(Material.LIME_CONCRETE, player, "accept-button-text", "gui-accept-lore"));
        inventory.setItem(denySlot(size), button(Material.RED_CONCRETE, player, "deny-button-text", "gui-deny-lore"));
        inventory.setItem(refreshSlot(size), button(winter ? Material.SNOWBALL : Material.CLOCK, player, "refresh-button", "gui-refresh-lore"));
        if (!requests.getOutgoingRequests(owner).isEmpty()) {
            inventory.setItem(cancelSlot(size), button(Material.BARRIER, player, "gui-cancel-button", "gui-cancel-lore"));
        }
    }

    private static ItemStack frame(Material material) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack button(Material material, Player player, String nameKey, String loreKey) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(theme.legacy(config.getMessage(player, nameKey)));
        meta.setLore(Collections.singletonList(theme.legacy(config.getMessage(player, loreKey))));
        item.setItemMeta(meta);
        return item;
    }

    private record Info(String environment, String biome, int height, int health, String danger) {
    }
}
