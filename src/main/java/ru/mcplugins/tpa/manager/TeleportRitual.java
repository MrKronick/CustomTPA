package ru.mcplugins.tpa.manager;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.util.MessageUtil;

public class TeleportRitual {

    private final ConfigManager config;
    private final ThemeManager theme;
    private final Player player;
    private final int totalSteps;
    private final Particle particle;
    private final Sound sound;
    private BossBar bar;

    public TeleportRitual(ConfigManager config, ThemeManager theme, Player player, int totalSteps) {
        this.config = config;
        this.theme = theme;
        this.player = player;
        this.totalSteps = Math.max(1, totalSteps);
        this.particle = config.isRitualSpiral() ? theme.particle() : null;
        this.sound = config.isRitualSounds() ? config.getCountdownSound() : null;
        if (config.isRitualBossBar()) {
            bar = Bukkit.createBossBar("", theme.barColor(), BarStyle.SEGMENTED_10);
            bar.setProgress(0.0);
            bar.addPlayer(player);
        }
    }

    public void tick(int step, int secondsLeft) {
        double progress = Math.min(1.0, step / (double) totalSteps);
        boolean secondMark = step == 1 || step % 10 == 0;
        if (secondMark) {
            var text = config.formatReplace(player, null, "teleport-delay", "%seconds%", String.valueOf(secondsLeft));
            if (bar != null) {
                bar.setTitle(theme.legacy(text));
            } else {
                MessageUtil.sendActionBar(player, text);
            }
        }
        if (bar != null) {
            bar.setProgress(progress);
        }
        if (particle != null) {
            spiral(step, progress);
        }
        if (sound != null && secondMark) {
            float pitch = (float) (0.6 + 1.4 * progress);
            player.playSound(player.getLocation(), sound, 0.6f, pitch);
        }
    }

    public void end() {
        if (bar != null) {
            bar.removeAll();
            bar = null;
        }
    }

    private void spiral(int step, double progress) {
        Location base = player.getLocation();
        World world = base.getWorld();
        if (world == null) {
            return;
        }
        double radius = 1.0 - 0.5 * progress;
        double angle = step * 0.55;
        double height = 0.1 + 1.9 * progress;
        try {
            for (int arm = 0; arm < 2; arm++) {
                double a = angle + arm * Math.PI;
                Location at = base.clone().add(Math.cos(a) * radius, height, Math.sin(a) * radius);
                world.spawnParticle(particle, at, 1, 0, 0, 0, 0);
            }
        } catch (IllegalArgumentException ignored) {
        }
    }

    public static void arrival(ConfigManager config, ThemeManager theme, Player player) {
        if (!config.isRitualEnabled() || !config.isRitualArrival()) {
            return;
        }
        Location at = player.getLocation().add(0, 1, 0);
        World world = at.getWorld();
        if (world == null) {
            return;
        }
        Particle burst = theme.particle();
        if (burst != null) {
            try {
                world.spawnParticle(burst, at, 50, 0.6, 0.8, 0.6, 0.05);
            } catch (IllegalArgumentException ignored) {
            }
        }
        Sound arrival = theme.arrivalSound();
        if (arrival != null) {
            player.playSound(player.getLocation(), arrival, 1.0f, 1.2f);
        }
    }
}
