package ru.mcplugins.tpa.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.bungeecord.BungeeComponentSerializer;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;

public final class MessageUtil {

    private static final BungeeComponentSerializer SERIALIZER = BungeeComponentSerializer.get();

    private MessageUtil() {
    }

    public static void send(Player player, Component message) {
        if (player == null || message == null) {
            return;
        }
        BaseComponent[] plain = SERIALIZER.serialize(message);
        if (plain.length == 0) {
            return;
        }
        Component accent = TPAPlugin.getInstance().getTheme().accent();
        BaseComponent[] components = accent == null ? plain : SERIALIZER.serialize(accent.append(message));
        TPAPlugin.getInstance().getPlatform().runEntity(player, () -> {
            if (player.isOnline()) {
                player.spigot().sendMessage(components);
            }
        });
    }

    public static void sendActionBar(Player player, Component message) {
        if (player == null || message == null) {
            return;
        }
        BaseComponent[] components = SERIALIZER.serialize(message);
        if (components.length == 0) {
            return;
        }
        TPAPlugin.getInstance().getPlatform().runEntity(player, () -> {
            if (player.isOnline()) {
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, components);
            }
        });
    }
}
