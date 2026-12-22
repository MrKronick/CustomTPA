package ru.mcplugins.tpa.manager;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;

public final class SafetyChecker {

    private SafetyChecker() {
    }

    public static String check(Location location, ConfigManager config) {
        World world = location.getWorld();
        if (world == null) {
            return null;
        }
        Block feet = location.getBlock();
        if (isHot(feet.getType()) || isHot(feet.getRelative(BlockFace.DOWN).getType())) {
            return "lava";
        }
        if (location.getBlockY() <= world.getMinHeight() + 1) {
            return "void";
        }
        boolean ground = false;
        int fall = config.getSafeFallDistance();
        for (int i = 1; i <= fall; i++) {
            Material material = feet.getRelative(BlockFace.DOWN, i).getType();
            if (isHot(material)) {
                return "lava";
            }
            if (!material.isAir()) {
                ground = true;
                break;
            }
        }
        if (!ground) {
            return "fall";
        }
        int limit = config.getSafeMobCount();
        if (limit > 0) {
            double radius = config.getSafeMobRadius();
            int mobs = 0;
            for (Entity entity : world.getNearbyEntities(location, radius, radius, radius)) {
                if (entity instanceof Monster) {
                    mobs++;
                }
            }
            if (mobs >= limit) {
                return "mobs";
            }
        }
        return null;
    }

    private static boolean isHot(Material material) {
        return material == Material.LAVA
                || material == Material.FIRE
                || material == Material.SOUL_FIRE
                || material == Material.MAGMA_BLOCK
                || material == Material.CAMPFIRE
                || material == Material.SOUL_CAMPFIRE
                || material == Material.CACTUS;
    }
}
