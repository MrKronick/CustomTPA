package ru.mcplugins.tpa.manager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;

import java.time.LocalDate;

public class ThemeManager {

    private static final LegacyComponentSerializer HEX = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();
    private static final LegacyComponentSerializer BASIC = LegacyComponentSerializer.legacySection();

    private final ConfigManager config;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Component accent = miniMessage.deserialize("<#9be7ff>❄</#9be7ff> ");

    public ThemeManager(ConfigManager config) {
        this.config = config;
    }

    public boolean isWinter() {
        String mode = config.getTheme();
        if (mode.equals("winter")) {
            return true;
        }
        if (mode.equals("auto")) {
            int month = LocalDate.now().getMonthValue();
            return month == 12 || month <= 2;
        }
        return false;
    }

    public Component accent() {
        return isWinter() ? accent : null;
    }

    public String legacy(Component component) {
        return HEX.serialize(component);
    }

    public String title(Component component) {
        if (!isWinter()) {
            return HEX.serialize(component);
        }
        String plain = BASIC.serialize(component).replaceAll("§.", "");
        return HEX.serialize(miniMessage.deserialize("<gradient:#e8fbff:#7fc8ff>❄ " + miniMessage.escapeTags(plain) + " ❄</gradient>"));
    }

    public Material frameMain() {
        return isWinter() ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE;
    }

    public Material frameAlt() {
        return isWinter() ? Material.WHITE_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE;
    }

    public BarColor barColor() {
        return isWinter() ? BarColor.WHITE : BarColor.PURPLE;
    }

    public Particle particle() {
        return config.getRitualParticle(isWinter());
    }

    public Sound arrivalSound() {
        return config.getArrivalSound(isWinter());
    }
}
