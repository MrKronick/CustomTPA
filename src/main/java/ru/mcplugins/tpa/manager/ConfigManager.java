package ru.mcplugins.tpa.manager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import ru.mcplugins.tpa.util.PapiBridge;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConfigManager {

    private static final Pattern OTHER_PLACEHOLDER = Pattern.compile("%other_([^%\\s]+)%");
    private static final Pattern ANY_PLACEHOLDER = Pattern.compile("%([^%\\s]+)%");
    private static final Pattern LEGACY_HEX_X = Pattern.compile("[§&]x([§&][0-9A-Fa-f]){6}");
    private static final Pattern AMP_HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Map<String, String> LEGACY_COLORS = new LinkedHashMap<>();
    private static final Map<String, String> LANGUAGE_ALIASES = new HashMap<>();

    private static final List<String> BUNDLED_LANGUAGES = Arrays.asList(
        "messages.yml", "messages_ru.yml", "messages_uk.yml", "messages_de.yml",
        "messages_fr.yml", "messages_es.yml", "messages_pt_br.yml", "messages_tr.yml",
        "messages_it.yml", "messages_pl.yml", "messages_zh_cn.yml", "messages_ja.yml",
        "messages_fi.yml", "messages_ko.yml", "messages_sv.yml", "messages_nl.yml",
        "messages_cs.yml", "messages_hu.yml", "messages_ro.yml",
        "messages_nb.yml", "messages_da.yml", "messages_el.yml", "messages_id.yml",
        "messages_ar.yml", "messages_vi.yml",
        "messages_sk.yml", "messages_bg.yml", "messages_he.yml", "messages_th.yml",
                "messages_tl.yml", "messages_hi.yml", "messages_pt.yml", "messages_hr.yml",
                "messages_sl.yml", "messages_lt.yml", "messages_lv.yml", "messages_et.yml",
                "messages_sr.yml", "messages_mk.yml", "messages_ca.yml", "messages_bn.yml",
                "messages_ur.yml", "messages_fa.yml", "messages_ms.yml", "messages_sw.yml",
                "messages_af.yml", "messages_is.yml", "messages_gl.yml", "messages_eu.yml",
                "messages_eo.yml", "messages_pa.yml", "messages_mr.yml", "messages_te.yml",
                "messages_ta.yml", "messages_gu.yml", "messages_kn.yml", "messages_ml.yml",
                "messages_ne.yml", "messages_si.yml", "messages_my.yml", "messages_kk.yml",
                "messages_uz.yml", "messages_az.yml", "messages_ka.yml", "messages_hy.yml",
                "messages_km.yml", "messages_lo.yml", "messages_mn.yml", "messages_so.yml",
                "messages_zu.yml", "messages_am.yml", "messages_ku.yml", "messages_ps.yml",
                "messages_tg.yml", "messages_ky.yml"
    );

    static {
        String[][] colors = {
                {"0", "<black>"}, {"1", "<dark_blue>"}, {"2", "<dark_green>"}, {"3", "<dark_aqua>"},
                {"4", "<dark_red>"}, {"5", "<dark_purple>"}, {"6", "<gold>"}, {"7", "<gray>"},
                {"8", "<dark_gray>"}, {"9", "<blue>"}, {"a", "<green>"}, {"b", "<aqua>"},
                {"c", "<red>"}, {"d", "<light_purple>"}, {"e", "<yellow>"}, {"f", "<white>"},
                {"l", "<bold>"}, {"o", "<italic>"}, {"n", "<underlined>"}, {"m", "<strikethrough>"},
                {"k", "<obfuscated>"}, {"r", "<reset>"}
        };
        for (String[] entry : colors) {
            LEGACY_COLORS.put("&" + entry[0], entry[1]);
            LEGACY_COLORS.put("§" + entry[0], entry[1]);
        }
        LANGUAGE_ALIASES.put("fil", "tl");
        LANGUAGE_ALIASES.put("nn", "nb");
        LANGUAGE_ALIASES.put("no", "nb");
        LANGUAGE_ALIASES.put("iw", "he");
        LANGUAGE_ALIASES.put("in", "id");
    }

    private final JavaPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, String> playerLanguages = new ConcurrentHashMap<>();
    private final Set<String> warnedPlaceholders = ConcurrentHashMap.newKeySet();
    private volatile Map<String, FileConfiguration> languageCache = new HashMap<>();
    private volatile String forcedLanguage;
    private volatile FileConfiguration embeddedEnglish = new YamlConfiguration();

    private volatile FileConfiguration config;
    private volatile Set<String> filterList = Collections.emptySet();
    private volatile String filterMode = "blacklist";
    private volatile boolean papiEnabled;
    private volatile Sound countdownSound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
    private volatile Sound requestSound;
    private volatile Sound guiOpenSound;
    private volatile Particle teleportParticle;
    private volatile Particle ritualParticle;
    private volatile Particle winterParticle;
    private volatile Particle classicParticle;
    private volatile Sound arrivalSound;
    private volatile Sound winterArrival;
    private volatile Sound classicArrival;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        loadConfig();
        updateLanguageFiles();
        loadLanguages();
    }

    private void loadConfig() {
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }
        FileConfiguration loaded = YamlConfiguration.loadConfiguration(configFile);
        config = loaded;

        filterMode = loaded.getString("world-filter-mode", "blacklist").toLowerCase(Locale.ROOT);
        Set<String> worlds = new HashSet<>();
        for (String world : loaded.getStringList("world-filter-list")) {
            worlds.add(world.toLowerCase(Locale.ROOT));
        }
        filterList = worlds;

        papiEnabled = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;

        Sound countdown = resolveSound(loaded.getString("countdown-sound", "ENTITY_EXPERIENCE_ORB_PICKUP"));
        if (countdown == null) {
            plugin.getLogger().warning("Invalid countdown-sound in config.yml, using default.");
            countdown = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }
        countdownSound = countdown;

        String requestName = loaded.getString("request-sound.sound", "BLOCK_NOTE_BLOCK_PLING");
        requestSound = resolveSound(requestName);
        if (requestSound == null) {
            plugin.getLogger().warning("Invalid request-sound.sound in config.yml: " + requestName);
        }

        String guiName = loaded.getString("gui-open-sound", "");
        guiOpenSound = guiName == null || guiName.isBlank() ? null : resolveSound(guiName);

        winterParticle = resolveParticle("SNOWFLAKE");
        classicParticle = resolveParticle("PORTAL");
        winterArrival = resolveSound("BLOCK_AMETHYST_BLOCK_CHIME");
        classicArrival = resolveSound("ENTITY_ENDERMAN_TELEPORT");
        String ritualParticleName = loaded.getString("ritual.particle", "");
        ritualParticle = ritualParticleName == null || ritualParticleName.isBlank() ? null : resolveParticle(ritualParticleName);
        String arrivalName = loaded.getString("ritual.arrival-sound", "");
        arrivalSound = arrivalName == null || arrivalName.isBlank() ? null : resolveSound(arrivalName);

        String particleName = loaded.getString("teleport-effects.particle", "PORTAL");
        teleportParticle = resolveParticle(particleName);
        if (teleportParticle == null && loaded.getBoolean("teleport-effects.enabled", false)) {
            plugin.getLogger().warning("Invalid teleport-effects.particle in config.yml: " + particleName);
        }
    }

    private Sound resolveSound(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String value = name.trim();
        if (value.indexOf('.') >= 0 || value.indexOf(':') >= 0) {
            NamespacedKey key = NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
            return key == null ? null : Registry.SOUNDS.get(key);
        }
        try {
            Object found = Sound.class.getField(value.toUpperCase(Locale.ROOT)).get(null);
            return found instanceof Sound ? (Sound) found : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private Particle resolveParticle(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            Object found = Particle.class.getField(name.trim().toUpperCase(Locale.ROOT)).get(null);
            return found instanceof Particle ? (Particle) found : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private void updateLanguageFiles() {
        File langFolder = new File(plugin.getDataFolder(), "lang");
        if (!langFolder.exists()) {
            langFolder.mkdirs();
        }

        File versionFile = new File(plugin.getDataFolder(), "version.txt");
        String currentVersion = plugin.getDescription().getVersion();
        String savedVersion = null;
        if (versionFile.exists()) {
            try (BufferedReader reader = Files.newBufferedReader(versionFile.toPath(), StandardCharsets.UTF_8)) {
                savedVersion = reader.readLine();
            } catch (IOException ignored) {
            }
        }
        boolean versionChanged = !currentVersion.equals(savedVersion);
        boolean overwrite = versionChanged && config.getBoolean("lang-overwrite-on-update", false);

        for (String fileName : BUNDLED_LANGUAGES) {
            File outFile = new File(langFolder, fileName);
            try (InputStream in = plugin.getResource("lang/" + fileName)) {
                if (in == null) {
                    continue;
                }
                if (!outFile.exists()) {
                    Files.copy(in, outFile.toPath());
                } else if (overwrite) {
                    Files.copy(outFile.toPath(), new File(langFolder, fileName + ".bak").toPath(), StandardCopyOption.REPLACE_EXISTING);
                    Files.copy(in, outFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } else if (versionChanged) {
                    mergeMissingKeys(outFile, in);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Could not update " + fileName + ": " + e.getMessage());
            }
        }

        if (versionChanged) {
            try {
                Files.writeString(versionFile.toPath(), currentVersion, StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not write version.txt: " + e.getMessage());
            }
        }
    }

    private void mergeMissingKeys(File file, InputStream defaultsStream) throws IOException {
        YamlConfiguration existing = YamlConfiguration.loadConfiguration(file);
        YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultsStream, StandardCharsets.UTF_8));
        boolean updated = false;
        for (String key : defaults.getKeys(true)) {
            if (!existing.contains(key)) {
                existing.set(key, defaults.get(key));
                updated = true;
            }
        }
        if (updated) {
            existing.save(file);
            plugin.getLogger().info("Language file updated: " + file.getName() + " (new keys added)");
        }
    }

    private void loadLanguages() {
        File langFolder = new File(plugin.getDataFolder(), "lang");
        if (!langFolder.exists()) {
            langFolder.mkdirs();
        }

        Map<String, FileConfiguration> loaded = new HashMap<>();
        File[] files = langFolder.listFiles((dir, name) -> name.startsWith("messages") && name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String base = file.getName().substring(0, file.getName().length() - 4);
                String code;
                if (base.equals("messages")) {
                    code = "en";
                } else if (base.startsWith("messages_")) {
                    code = base.substring("messages_".length()).toLowerCase(Locale.ROOT);
                } else {
                    continue;
                }
                loaded.put(code, YamlConfiguration.loadConfiguration(file));
            }
        }

        try (InputStream in = plugin.getResource("lang/messages.yml")) {
            if (in != null) {
                try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    embeddedEnglish = YamlConfiguration.loadConfiguration(reader);
                }
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Could not read bundled English messages: " + e.getMessage());
        }

        if (!loaded.containsKey("en")) {
            plugin.getLogger().warning("English language file not found, using bundled defaults.");
        }
        languageCache = loaded;
        applyForcedLanguage();
    }

    private void applyForcedLanguage() {
        String value = config.getString("force-language", "").trim();
        if (value.isEmpty()) {
            forcedLanguage = null;
            return;
        }
        String code = resolveLanguage(value);
        String wanted = value.toLowerCase(Locale.ROOT).replace('-', '_');
        if (code.equals("en") && !wanted.startsWith("en")) {
            plugin.getLogger().warning("Unknown force-language in config.yml: " + value + ". Player locales are used instead.");
            forcedLanguage = null;
            return;
        }
        forcedLanguage = code;
    }

    private String resolveLanguage(String locale) {
        Map<String, FileConfiguration> cache = languageCache;
        String value = locale == null ? "" : locale.toLowerCase(Locale.ROOT).replace('-', '_');
        if (cache.containsKey(value)) {
            return value;
        }
        int separator = value.indexOf('_');
        String prefix = separator > 0 ? value.substring(0, separator) : value;
        if (cache.containsKey(prefix)) {
            return prefix;
        }
        String alias = LANGUAGE_ALIASES.get(prefix);
        if (alias != null && cache.containsKey(alias)) {
            return alias;
        }
        return "en";
    }

    public void setPlayerLanguage(Player player) {
        playerLanguages.put(player.getUniqueId(), resolveLanguage(player.getLocale()));
    }

    public void removePlayerLanguage(Player player) {
        playerLanguages.remove(player.getUniqueId());
    }

    private String lookup(Player player, String key) {
        Map<String, FileConfiguration> cache = languageCache;
        String code = forcedLanguage;
        if (code == null) {
            code = player == null ? "en" : playerLanguages.getOrDefault(player.getUniqueId(), "en");
        }
        FileConfiguration selected = cache.get(code);
        if (selected != null) {
            String value = selected.getString(key);
            if (value != null) {
                return value;
            }
        }
        FileConfiguration english = cache.get("en");
        if (english != null) {
            String value = english.getString(key);
            if (value != null) {
                return value;
            }
        }
        return embeddedEnglish.getString(key);
    }

    public Component getMessage(Player player, String key) {
        String raw = lookup(player, key);
        if (raw == null) {
            raw = "<red>Missing message: " + key + "</red>";
        }
        if (raw.isEmpty()) {
            return Component.empty();
        }
        return miniMessage.deserialize(convertLegacyToMiniMessage(raw));
    }

    public String getRawMessage(Player player, String key) {
        String raw = lookup(player, key);
        return raw == null ? "" : raw;
    }

    public String escape(String value) {
        return miniMessage.escapeTags(value == null ? "" : value);
    }

    public Component format(Player receiver, Player other, String key) {
        String raw = getRawMessage(receiver, key);
        if (raw.isEmpty()) {
            return Component.empty();
        }
        return formatRaw(receiver, other, raw);
    }

    public Component formatReplace(Player receiver, Player other, String key, String... pairs) {
        String raw = getRawMessage(receiver, key);
        if (raw.isEmpty()) {
            return Component.empty();
        }
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            raw = raw.replace(pairs[i], pairs[i + 1]);
        }
        return formatRaw(receiver, other, raw);
    }

    public Component formatRaw(Player receiver, Player other, String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        raw = raw.replace("%other_name%", escape(other != null ? other.getName() : "Unknown"));
        raw = applyPlaceholders(raw, receiver, other);
        return miniMessage.deserialize(convertLegacyToMiniMessage(raw));
    }

    private String applyPlaceholders(String raw, Player receiver, Player other) {
        if (!papiEnabled) {
            return raw;
        }
        Matcher otherMatcher = OTHER_PLACEHOLDER.matcher(raw);
        StringBuilder builder = new StringBuilder();
        while (otherMatcher.find()) {
            String value = "";
            if (other != null) {
                String token = "%" + otherMatcher.group(1) + "%";
                value = PapiBridge.apply(other, token);
                if (value.equals(token)) {
                    warnUnresolved(token);
                    value = "";
                }
            }
            otherMatcher.appendReplacement(builder, Matcher.quoteReplacement(escape(value)));
        }
        otherMatcher.appendTail(builder);
        raw = builder.toString();

        if (receiver == null) {
            return raw;
        }
        Matcher anyMatcher = ANY_PLACEHOLDER.matcher(raw);
        builder = new StringBuilder();
        while (anyMatcher.find()) {
            String token = anyMatcher.group();
            String value = PapiBridge.apply(receiver, token);
            String replacement = token.equals(value) ? token : escape(value);
            anyMatcher.appendReplacement(builder, Matcher.quoteReplacement(replacement));
        }
        anyMatcher.appendTail(builder);
        return builder.toString();
    }

    private void warnUnresolved(String token) {
        if (warnedPlaceholders.add(token)) {
            plugin.getLogger().warning("Placeholder " + token + " could not be resolved and is hidden in messages. "
                    + "Install the matching PlaceholderAPI expansion (for example: /papi ecloud download LuckPerms, then /papi reload).");
        }
    }

    public static String convertLegacyToMiniMessage(String input) {
        if (input == null) {
            return "";
        }
        Matcher xMatcher = LEGACY_HEX_X.matcher(input);
        StringBuilder builder = new StringBuilder();
        while (xMatcher.find()) {
            String hex = xMatcher.group().replaceAll("[§&xX]", "");
            xMatcher.appendReplacement(builder, Matcher.quoteReplacement("<#" + hex + ">"));
        }
        xMatcher.appendTail(builder);
        String result = builder.toString();

        Matcher hexMatcher = AMP_HEX.matcher(result);
        builder = new StringBuilder();
        while (hexMatcher.find()) {
            hexMatcher.appendReplacement(builder, Matcher.quoteReplacement("<#" + hexMatcher.group(1) + ">"));
        }
        hexMatcher.appendTail(builder);
        result = builder.toString();

        for (Map.Entry<String, String> entry : LEGACY_COLORS.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }

    public void reload() {
        playerLanguages.clear();
        warnedPlaceholders.clear();
        loadConfig();
        updateLanguageFiles();
        loadLanguages();
        for (Player player : Bukkit.getOnlinePlayers()) {
            setPlayerLanguage(player);
        }
    }

    public int getCooldown() {
        return Math.max(0, config.getInt("cooldown", 0));
    }

    public int getDelay() {
        return Math.max(0, config.getInt("delay", 3));
    }

    public int getRequestTimeout() {
        return Math.max(1, config.getInt("request-timeout", 60));
    }

    public int getDailyLimit() {
        return Math.max(0, config.getInt("daily-limit", 0));
    }

    public Sound getCountdownSound() {
        return countdownSound;
    }

    public boolean isRequestSoundEnabled() {
        return config.getBoolean("request-sound.enabled", true);
    }

    public Sound getRequestSound() {
        return requestSound;
    }

    public Sound getGuiOpenSound() {
        return guiOpenSound;
    }

    public boolean isWarmWelcomeEnabled() {
        return config.getBoolean("warm-welcome.enabled", false);
    }

    public boolean isTeleportEffectsEnabled() {
        return config.getBoolean("teleport-effects.enabled", false);
    }

    public Particle getTeleportParticle() {
        return teleportParticle;
    }

    public int getTeleportParticleCount() {
        return Math.max(1, Math.min(500, config.getInt("teleport-effects.count", 30)));
    }

    public boolean isRequestLoggingEnabled() {
        return config.getBoolean("request-logging.enabled", false);
    }

    public String getRequestLogFile() {
        return config.getString("request-logging.file", "tpa.log");
    }

    public int getMaxLogDays() {
        return Math.max(1, config.getInt("max-log-days", 7));
    }

    public boolean isWorldFiltered(String worldName) {
        Set<String> list = filterList;
        if (list.isEmpty()) {
            return false;
        }
        boolean listed = list.contains(worldName.toLowerCase(Locale.ROOT));
        return filterMode.equals("whitelist") ? !listed : listed;
    }

    public boolean isUpdateCheckerEnabled() {
        return config.getBoolean("update-checker", true);
    }

    public boolean isTpaBackEnabled() {
        return config.getBoolean("tpa-back.enabled", true);
    }

    public boolean isForceTpaEnabled() {
        return config.getBoolean("force-tpa.enabled", true);
    }

    public boolean isForceNotifyEnabled() {
        return config.getBoolean("force-tpa.notify-target", true);
    }

    public double getTpaCost() {
        return Math.max(0D, config.getDouble("tpa-cost", 0D));
    }

    public double getTpaHereCost() {
        return Math.max(0D, config.getDouble("tpahere-cost", 0D));
    }

    public boolean isRefundEnabled() {
        return config.getBoolean("refund-on-cancel", true);
    }

    public String getCommandSetting(String command, String field) {
        String value = config.getString("commands." + command + "." + field);
        return value == null || value.isBlank() ? null : value;
    }

    public boolean isHomesEnabled() {
        return config.getBoolean("homes.enabled", false);
    }

    public int getHomesDefaultLimit() {
        return Math.max(1, config.getInt("homes.default-limit", 3));
    }

    public int getHomesCooldown() {
        return Math.max(0, config.getInt("homes.cooldown", 0));
    }

    public boolean isWarpsEnabled() {
        return config.getBoolean("warps.enabled", false);
    }

    public int getWarpsCooldown() {
        return Math.max(0, config.getInt("warps.cooldown", 0));
    }

    public boolean isPerWarpPermission() {
        return config.getBoolean("warps.per-warp-permission", false);
    }

    public boolean isSpawnEnabled() {
        return config.getBoolean("spawn.enabled", false);
    }

    public int getSpawnCooldown() {
        return Math.max(0, config.getInt("spawn.cooldown", 0));
    }

    public boolean isSpawnPerWorld() {
        return config.getBoolean("spawn.per-world", false);
    }

    public boolean isSpawnOnFirstJoin() {
        return config.getBoolean("spawn.teleport-on-first-join", false);
    }

    public boolean isSpawnOnRespawn() {
        return config.getBoolean("spawn.teleport-on-respawn", false);
    }

    public int getMaxTeleportsPerSecond() {
        return Math.max(0, config.getInt("performance.max-teleports-per-second", 10));
    }

    public int getMaxQueuedTeleports() {
        return Math.max(1, config.getInt("performance.max-queued-teleports", 200));
    }

    public net.kyori.adventure.text.Component parse(String raw) {
        return miniMessage.deserialize(convertLegacyToMiniMessage(raw));
    }

    public boolean isLaterEnabled() {
        return config.getBoolean("later.enabled", true);
    }

    public long getLaterMaxSeconds() {
        long seconds = DurationParser.seconds(config.getString("later.max-delay", "7d"));
        return seconds > 0 ? seconds : 604800L;
    }

    public int getLaterLimit() {
        return Math.max(1, config.getInt("later.max-per-player", 3));
    }

    public boolean isHistoryEnabled() {
        return config.getBoolean("history.enabled", true);
    }

    public int getHistoryLimit() {
        return Math.max(1, Math.min(500, config.getInt("history.max-entries", 100)));
    }

    public boolean isCombatEnabled() {
        return config.getBoolean("combat.enabled", false);
    }

    public int getCombatSeconds() {
        return Math.max(1, config.getInt("combat.duration", 15));
    }

    public boolean isCombatMobsEnabled() {
        return config.getBoolean("combat.include-mobs", false);
    }

    public int getMaxActiveRequests() {
        return Math.max(1, config.getInt("performance.max-active-requests", 500));
    }

    public String getTheme() {
        return config.getString("theme", "winter").toLowerCase(Locale.ROOT);
    }

    public boolean isRitualEnabled() {
        return config.getBoolean("ritual.enabled", true);
    }

    public boolean isRitualBossBar() {
        return config.getBoolean("ritual.bossbar", true);
    }

    public boolean isRitualSpiral() {
        return config.getBoolean("ritual.spiral", true);
    }

    public boolean isRitualSounds() {
        return config.getBoolean("ritual.sounds", true);
    }

    public boolean isRitualArrival() {
        return config.getBoolean("ritual.arrival-burst", true);
    }

    public boolean isCancelOnDamage() {
        return config.getBoolean("ritual.cancel-on-damage", true);
    }

    public Particle getRitualParticle(boolean winter) {
        if (ritualParticle != null) {
            return ritualParticle;
        }
        return winter ? winterParticle : classicParticle;
    }

    public Sound getArrivalSound(boolean winter) {
        if (arrivalSound != null) {
            return arrivalSound;
        }
        return winter ? winterArrival : classicArrival;
    }

    public String getSafeMode() {
        return config.getString("safe-teleport.mode", "warn").toLowerCase(Locale.ROOT);
    }

    public int getSafeFallDistance() {
        return Math.max(2, Math.min(64, config.getInt("safe-teleport.fall-distance", 8)));
    }

    public int getSafeMobRadius() {
        return Math.max(2, Math.min(32, config.getInt("safe-teleport.mob-radius", 8)));
    }

    public int getSafeMobCount() {
        return Math.max(0, config.getInt("safe-teleport.mob-count", 4));
    }

    public int getMaxFavorites() {
        return Math.max(1, config.getInt("players.max-favorites", 30));
    }

    public int getMaxBlocked() {
        return Math.max(1, config.getInt("players.max-blocked", 100));
    }

    public boolean isEssentialsSyncEnabled() {
        return config.getBoolean("essentialsx-sync.enabled", false);
    }

    public boolean isEssentialsRespectCooldown() {
        return config.getBoolean("essentialsx-sync.respect-essentials-cooldown", true);
    }

    public boolean isEssentialsUpdateCooldown() {
        return config.getBoolean("essentialsx-sync.update-essentials-cooldown", true);
    }

    public boolean isAutoAcceptHereEnabled() {
        return config.getBoolean("auto-accept-tpahere", false);
    }
}
