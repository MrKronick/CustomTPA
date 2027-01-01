package ru.mcplugins.tpa;

import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import ru.mcplugins.tpa.storage.DataStore;
import ru.mcplugins.tpa.storage.Storages;
import ru.mcplugins.tpa.commands.CustomTPACommand;
import ru.mcplugins.tpa.commands.FeatureCommand;
import ru.mcplugins.tpa.commands.LocationCommands;
import ru.mcplugins.tpa.commands.StatsCommand;
import ru.mcplugins.tpa.commands.TPAAutoCommand;
import ru.mcplugins.tpa.commands.TPABackCommand;
import ru.mcplugins.tpa.commands.TPACancelCommand;
import ru.mcplugins.tpa.commands.TPACommand;
import ru.mcplugins.tpa.commands.TPADenyCommand;
import ru.mcplugins.tpa.commands.TPAForceCommand;
import ru.mcplugins.tpa.commands.TPFriendsCommand;
import ru.mcplugins.tpa.commands.TPListCommand;
import ru.mcplugins.tpa.commands.TPAHereCommand;
import ru.mcplugins.tpa.commands.TPAToggleCommand;
import ru.mcplugins.tpa.commands.TPAcceptCommand;
import ru.mcplugins.tpa.gui.GUIHandler;
import ru.mcplugins.tpa.gui.GUIListener;
import ru.mcplugins.tpa.manager.ConfigManager;
import ru.mcplugins.tpa.manager.CombatListener;
import ru.mcplugins.tpa.manager.CombatManager;
import ru.mcplugins.tpa.commands.TPAHistoryCommand;
import ru.mcplugins.tpa.commands.TPALaterCommand;
import ru.mcplugins.tpa.manager.DamageListener;
import ru.mcplugins.tpa.manager.HistoryManager;
import ru.mcplugins.tpa.manager.ScheduleService;
import ru.mcplugins.tpa.manager.EssentialsImport;
import ru.mcplugins.tpa.manager.PlayerDataManager;
import ru.mcplugins.tpa.manager.ThemeManager;
import ru.mcplugins.tpa.manager.EconomyManager;
import ru.mcplugins.tpa.manager.HomeManager;
import ru.mcplugins.tpa.manager.RequestManager;
import ru.mcplugins.tpa.manager.RequestService;
import ru.mcplugins.tpa.manager.SpawnListener;
import ru.mcplugins.tpa.manager.SpawnManager;
import ru.mcplugins.tpa.manager.StatsManager;
import ru.mcplugins.tpa.manager.TeleportService;
import ru.mcplugins.tpa.manager.UpdateChecker;
import ru.mcplugins.tpa.manager.WarpManager;
import ru.mcplugins.tpa.placeholder.TPAExpansion;
import ru.mcplugins.tpa.platform.Platform;
import ru.mcplugins.tpa.platform.Platforms;
import ru.mcplugins.tpa.util.EssentialsBridge;
import ru.mcplugins.tpa.util.MessageUtil;
import ru.mcplugins.tpa.util.RequestLogger;

import java.sql.SQLException;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TPAPlugin extends JavaPlugin implements Listener {

    private static final String[] COMMAND_NAMES = {
            "tpa", "tpahere", "tpaccept", "tpadeny", "tpcancel", "tpatoggle",
            "customtpa", "tpaauto", "tpastats", "tpaback", "tpaforce", "tpfav", "tpblock", "tpfriends"
    };

    private static TPAPlugin instance;

    private final Set<UUID> knownPlayers = ConcurrentHashMap.newKeySet();
    private final Object playersLock = new Object();
    private Platform platform;
    private ConfigManager configManager;
    private RequestManager requestManager;
    private StatsManager statsManager;
    private EconomyManager economyManager;
    private TeleportService teleportService;
    private RequestService requestService;
    private UpdateChecker updateChecker;
    private GUIHandler guiHandler;
    private ThemeManager theme;
    private PlayerDataManager playerData;
    private HomeManager homeManager;
    private WarpManager warpManager;
    private SpawnManager spawnManager;
    private volatile RequestLogger requestLogger;
    private volatile EssentialsBridge essentials;
    private DataStore store;
    private HistoryManager historyManager;
    private ScheduleService scheduleService;
    private boolean knownPlayersLoaded;
    private Platform.Task saveTask;

    @Override
    public void onEnable() {
        instance = this;
        platform = Platforms.detect(this);

        printLogo();

        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        configManager = new ConfigManager(this);
        try {
            store = Storages.open(getDataFolder(), getLogger());
            statsManager = new StatsManager(this, store);
            playerData = new PlayerDataManager(this, store);
            homeManager = new HomeManager(this, configManager, store);
            warpManager = new WarpManager(this, store);
            spawnManager = new SpawnManager(this, configManager, store);
            loadKnownPlayers();
            historyManager = new HistoryManager(this, store, configManager);
            store.load("scheduled");
        } catch (SQLException | IllegalStateException e) {
            getLogger().severe("Storage error: " + e.getMessage());
            getLogger().severe("CustomTPA is disabled so that no data gets lost. Check the storage section in config.yml.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        theme = new ThemeManager(configManager);
        economyManager = new EconomyManager(this, !platform.isFolia());
        requestManager = new RequestManager(this);
        CombatManager combat = new CombatManager(configManager);
        teleportService = new TeleportService(this, configManager, statsManager, platform, theme, combat);
        requestService = new RequestService(this, requestManager, configManager, statsManager, economyManager, teleportService, platform, playerData);
        updateChecker = new UpdateChecker(this, "customtpa");
        guiHandler = new GUIHandler(requestManager, configManager, platform, playerData, theme);

        setupRequestLogger();
        setupEssentials();

        teleportService.setHistory(historyManager);
        scheduleService = new ScheduleService(this, store, configManager, platform, teleportService, playerData, requestService::refund);
        registerCommands();
        register("tpalater", new TPALaterCommand(requestManager, requestService, scheduleService, configManager));
        register("tpahistory", new TPAHistoryCommand(historyManager, configManager));
        scheduleService.start();
        registerLocationFeatures();
        applyCommandSettings();
        getServer().getPluginManager().registerEvents(new GUIListener(requestManager, requestService, configManager, guiHandler, playerData), this);
        getServer().getPluginManager().registerEvents(new DamageListener(teleportService, configManager), this);
        getServer().getPluginManager().registerEvents(new CombatListener(combat, teleportService, configManager, platform), this);
        getServer().getPluginManager().registerEvents(this, this);

        requestManager.start(requestService::expire);
        teleportService.start();

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new TPAExpansion(this, requestManager).register();
            getLogger().info("PlaceholderAPI expansion registered.");
        }

        try {
            new Metrics(this, 32220);
        } catch (Throwable e) {
            getLogger().warning("bStats could not be initialized: " + e.getMessage());
        }

        saveTask = platform.runAsyncTimer(this::saveData, 6000L, 6000L);

        for (Player online : Bukkit.getOnlinePlayers()) {
            configManager.setPlayerLanguage(online);
        }

        updateChecker.notifyConsole();
        getLogger().info("CustomTPA v" + getDescription().getVersion() + " by MrKronick loaded (" + (platform.isFolia() ? "Folia" : "Bukkit") + " scheduler).");
    }

    @Override
    public void onDisable() {
        if (saveTask != null) {
            saveTask.cancel();
        }
        if (requestManager != null) {
            requestManager.stop();
        }
        if (teleportService != null) {
            teleportService.stop();
        }
        if (scheduleService != null) {
            scheduleService.shutdown();
        }
        if (requestService != null) {
            requestService.shutdown();
        }
        saveData();
        if (requestLogger != null) {
            requestLogger.log("CustomTPA disabled.");
            requestLogger.close();
        }
        getLogger().info("CustomTPA disabled.");
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        configManager.setPlayerLanguage(player);
        if (player.hasPermission("customtpa.reload")) {
            updateChecker.notifyPlayer(player);
        }
        if (configManager.isWarmWelcomeEnabled() && knownPlayers.add(player.getUniqueId())) {
            MessageUtil.send(player, configManager.getMessage(player, "warm-welcome-message"));
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        configManager.removePlayerLanguage(player);
        teleportService.forget(player.getUniqueId());
        requestService.onQuit(player);
    }

    public void onConfigReloaded() {
        applyCommandSettings();
        setupEssentials();
        RequestLogger previous = requestLogger;
        setupRequestLogger();
        if (previous != null) {
            previous.close();
        }
    }

    private void setupEssentials() {
        essentials = null;
        if (!configManager.isEssentialsSyncEnabled()) {
            return;
        }
        if (platform.isFolia()) {
            getLogger().info("EssentialsX sync is not available on Folia.");
            return;
        }
        EssentialsBridge bridge = EssentialsBridge.create(this);
        if (bridge == null) {
            getLogger().warning("essentialsx-sync is enabled, but EssentialsX was not found or is not compatible.");
            return;
        }
        essentials = bridge;
        getLogger().info("EssentialsX teleport cooldown sync enabled.");
    }

    public EssentialsBridge getEssentials() {
        return essentials;
    }

    private void setupRequestLogger() {
        if (!configManager.isRequestLoggingEnabled()) {
            requestLogger = null;
            return;
        }
        requestLogger = new RequestLogger(getDataFolder(), configManager.getRequestLogFile(), configManager.getMaxLogDays());
    }

    public void logRequest(String message) {
        RequestLogger logger = requestLogger;
        if (logger != null) {
            logger.log(message);
        }
    }

    private void loadKnownPlayers() {
        YamlConfiguration playersConfig = store.load("players");
        knownPlayersLoaded = true;
        for (String key : playersConfig.getKeys(false)) {
            try {
                knownPlayers.add(UUID.fromString(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private void saveData() {
        if (historyManager != null) {
            historyManager.save();
        }
        if (statsManager != null) {
            statsManager.save();
        }
        if (playerData != null) {
            playerData.save();
        }
        if (homeManager != null) {
            homeManager.save();
        }
        if (warpManager != null) {
            warpManager.save();
        }
        if (spawnManager != null) {
            spawnManager.save();
        }
        if (!knownPlayersLoaded) {
            return;
        }
        synchronized (playersLock) {
            YamlConfiguration playersConfig = new YamlConfiguration();
            for (UUID uuid : knownPlayers) {
                playersConfig.set(uuid.toString(), true);
            }
            try {
                store.save("players", playersConfig);
            } catch (IOException e) {
                getLogger().warning("Could not save players data: " + e.getMessage());
            }
        }
    }

    private void register(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command not declared in plugin.yml: " + name);
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
    }

    private void applyCommandSettings() {
        for (String name : COMMAND_NAMES) {
            PluginCommand command = getCommand(name);
            if (command == null) {
                continue;
            }
            String description = configManager.getCommandSetting(name, "description");
            if (description != null) {
                command.setDescription(description.replace('&', '§'));
            }
            String usage = configManager.getCommandSetting(name, "usage");
            if (usage != null) {
                command.setUsage(usage.replace('&', '§'));
            }
        }
    }

    private void registerLocationFeatures() {
        boolean homes = configManager.isHomesEnabled();
        boolean warps = configManager.isWarpsEnabled();
        boolean spawn = configManager.isSpawnEnabled();
        if (!homes && !warps && !spawn) {
            return;
        }
        CommandMap map = commandMap();
        if (map == null) {
            getLogger().warning("Homes, warps and spawn need the server command map, which is not available here.");
            return;
        }
        for (FeatureCommand command : LocationCommands.create(configManager, homeManager, warpManager, spawnManager, teleportService)) {
            map.register("customtpa", command);
        }
        if (spawn) {
            getServer().getPluginManager().registerEvents(new SpawnListener(configManager, spawnManager, platform), this);
        }
        getLogger().info("Enabled: " + (homes ? "homes " : "") + (warps ? "warps " : "") + (spawn ? "spawn" : ""));
    }

    private CommandMap commandMap() {
        try {
            Method method = getServer().getClass().getMethod("getCommandMap");
            return (CommandMap) method.invoke(getServer());
        } catch (ReflectiveOperationException | ClassCastException e) {
            return null;
        }
    }

    private void registerCommands() {
        register("tpa", new TPACommand(configManager, requestService, guiHandler));
        register("tpahere", new TPAHereCommand(configManager, requestService));
        register("tpaccept", new TPAcceptCommand(requestManager, configManager, requestService));
        register("tpadeny", new TPADenyCommand(requestManager, configManager, requestService));
        register("tpcancel", new TPACancelCommand(configManager, requestService));
        register("tpatoggle", new TPAToggleCommand(requestManager, configManager));
        register("customtpa", new CustomTPACommand(this, configManager, new EssentialsImport(this, platform, homeManager, warpManager, configManager)));
        register("tpaauto", new TPAAutoCommand(requestManager, configManager));
        register("tpastats", new StatsCommand(configManager, statsManager));
        register("tpaback", new TPABackCommand(configManager, teleportService));
        register("tpaforce", new TPAForceCommand(configManager, teleportService));
        register("tpfav", new TPListCommand(TPListCommand.Kind.FAVORITES, configManager, playerData, requestService));
        register("tpblock", new TPListCommand(TPListCommand.Kind.BLOCKED, configManager, playerData, requestService));
        register("tpfriends", new TPFriendsCommand(configManager, playerData));
    }

    private void printLogo() {
        String reset = "\u001B[0m";
        String bold = "\u001B[1m";

        String[] colors = {
            "\u001B[38;5;226m",
            "\u001B[38;5;220m",
            "\u001B[38;5;214m",
            "\u001B[38;5;205m",
            "\u001B[38;5;135m",
            "\u001B[38;5;55m"
        };

        String[] lines = {
            "   ██████╗██╗   ██╗███████╗████████╗ ██████╗ ███╗   ███╗████████╗██████╗  █████╗ ",
            "  ██╔════╝██║   ██║██╔════╝╚══██╔══╝██╔═══██╗████╗ ████║╚══██╔══╝██╔══██╗██╔══██╗",
            "  ██║     ██║   ██║███████╗   ██║   ██║   ██║██╔████╔██║   ██║   ██████╔╝███████║",
            "  ██║     ██║   ██║╚════██║   ██║   ██║   ██║██║╚██╔╝██║   ██║   ██╔═══╝ ██╔══██║",
            "  ╚██████╗╚██████╔╝███████║   ██║   ╚██████╔╝██║ ╚═╝ ██║   ██║   ██║     ██║  ██║",
            "   ╚═════╝ ╚═════╝ ╚══════╝   ╚═╝    ╚═════╝ ╚═╝     ╚═╝   ╚═╝   ╚═╝     ╚═╝  ╚═╝"
        };

        StringBuilder logo = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            logo.append(colors[i]).append(lines[i]).append(reset).append("\n");
        }

        String cyan = "\u001B[36m";
        String gold = "\u001B[33m";

        logo.append("\n");
        logo.append(cyan).append(bold).append("   ═══════════════════════════════════════════════════════════════").append(reset).append("\n");
        logo.append(cyan).append(bold).append("   ✦ Teleport Requests Plugin v").append(getDescription().getVersion()).append(" ✦ 70 Languages ✦ by ").append(gold).append("MrKronick").append(reset).append(cyan).append(bold).append(" ✦").append(reset).append("\n");
        logo.append(cyan).append(bold).append("   ═══════════════════════════════════════════════════════════════").append(reset).append("\n");
        logo.append(cyan).append("   ✦ Running on ").append(getServer().getName()).append(" ").append(getServer().getVersion().split("-")[0]).append(reset).append("\n");
        logo.append(cyan).append("   ✦ Website: https://customtpa.mrkronick.site").append(reset).append("\n");
        logo.append(cyan).append(bold).append("   ═══════════════════════════════════════════════════════════════").append(reset);

        getLogger().info("\n" + logo.toString());
    }

    public static TPAPlugin getInstance() {
        return instance;
    }

    public Platform getPlatform() {
        return platform;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ThemeManager getTheme() {
        return theme;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }
}
