package ru.mcplugins.tpa.manager;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import ru.mcplugins.tpa.TPAPlugin;

import java.util.UUID;

public class EconomyManager {

    private final TPAPlugin plugin;
    private Economy economy;

    public EconomyManager(TPAPlugin plugin, boolean allowed) {
        this.plugin = plugin;
        if (!allowed) {
            plugin.getLogger().info("Economy features are not available on this server core.");
            return;
        }
        setupEconomy();
    }

    private void setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            plugin.getLogger().info("Vault not found, economy features disabled.");
            return;
        }
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (registration == null) {
            plugin.getLogger().warning("Vault found but no economy service registered.");
            return;
        }
        economy = registration.getProvider();
        plugin.getLogger().info("Vault economy successfully hooked.");
    }

    public boolean isEnabled() {
        return economy != null;
    }

    public boolean has(Player player, double amount) {
        if (!isEnabled() || amount <= 0) {
            return true;
        }
        try {
            return economy.has(player, amount);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public boolean charge(Player player, double amount) {
        if (!isEnabled() || amount <= 0) {
            return true;
        }
        try {
            if (!economy.has(player, amount)) {
                return false;
            }
            return economy.withdrawPlayer(player, amount).transactionSuccess();
        } catch (RuntimeException e) {
            return false;
        }
    }

    public boolean refund(UUID playerId, double amount) {
        if (!isEnabled() || amount <= 0) {
            return false;
        }
        try {
            return economy.depositPlayer(Bukkit.getOfflinePlayer(playerId), amount).transactionSuccess();
        } catch (RuntimeException e) {
            return false;
        }
    }

    public String format(double amount) {
        if (!isEnabled()) {
            return String.valueOf(amount);
        }
        return economy.format(amount);
    }
}
