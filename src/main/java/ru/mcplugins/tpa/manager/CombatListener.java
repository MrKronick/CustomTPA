package ru.mcplugins.tpa.manager;

import org.bukkit.Bukkit;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import ru.mcplugins.tpa.platform.Platform;
import ru.mcplugins.tpa.util.MessageUtil;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class CombatListener implements Listener {

    private final CombatManager combat;
    private final TeleportService teleports;
    private final ConfigManager config;
    private final Platform platform;
    private final Map<UUID, UUID> crystals = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, UUID> eldest) {
            return size() > 64;
        }
    });

    public CombatListener(CombatManager combat, TeleportService teleports, ConfigManager config, Platform platform) {
        this.combat = combat;
        this.teleports = teleports;
        this.config = config;
        this.platform = platform;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!config.isCombatEnabled()) {
            return;
        }
        Entity damager = origin(event.getDamager());
        Entity victim = event.getEntity();
        if (victim instanceof EnderCrystal) {
            if (damager instanceof Player) {
                crystals.put(victim.getUniqueId(), damager.getUniqueId());
            }
            return;
        }
        if (damager.equals(victim)) {
            return;
        }
        if (victim instanceof Player hurt && damager instanceof Player attacker) {
            tag(hurt);
            tag(attacker);
        } else if (config.isCombatMobsEnabled()) {
            if (victim instanceof Player hurt && damager instanceof LivingEntity) {
                tag(hurt);
            } else if (damager instanceof Player attacker && victim instanceof LivingEntity) {
                tag(attacker);
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        combat.clear(event.getEntity().getUniqueId());
    }

    private Entity origin(Entity damager) {
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            return shooter;
        }
        if (damager instanceof TNTPrimed tnt && tnt.getSource() != null) {
            return origin(tnt.getSource());
        }
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Entity source) {
            return source;
        }
        UUID owner = null;
        if (damager instanceof EnderCrystal) {
            owner = crystals.get(damager.getUniqueId());
        } else if (damager instanceof Tameable pet && pet.getOwner() != null) {
            owner = pet.getOwner().getUniqueId();
        }
        Player player = owner == null ? null : Bukkit.getPlayer(owner);
        return player != null ? player : damager;
    }

    private void tag(Player player) {
        if (player.hasPermission("customtpa.bypass.combat")) {
            return;
        }
        boolean fresh = combat.tag(player.getUniqueId());
        platform.runEntity(player, () -> {
            teleports.cancelForCombat(player);
            if (fresh) {
                MessageUtil.send(player, config.formatReplace(player, null, "combat-tagged", "%seconds%", String.valueOf(config.getCombatSeconds())));
            }
        });
    }
}
