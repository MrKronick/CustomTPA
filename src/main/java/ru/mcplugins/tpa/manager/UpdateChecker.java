package ru.mcplugins.tpa.manager;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import ru.mcplugins.tpa.TPAPlugin;
import ru.mcplugins.tpa.util.MessageUtil;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateChecker {

    private static final long CACHE_MILLIS = 3_600_000L;
    private static final int MAX_RESPONSE_BYTES = 2_097_152;
    private static final Pattern LEADING_DIGITS = Pattern.compile("^(\\d+)");

    private final TPAPlugin plugin;
    private final String currentVersion;
    private final String projectId;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile String latestVersion;
    private volatile long lastCheck;

    public UpdateChecker(TPAPlugin plugin, String projectId) {
        this.plugin = plugin;
        this.currentVersion = plugin.getDescription().getVersion();
        this.projectId = projectId;
    }

    public void check(Consumer<Boolean> callback) {
        long now = System.currentTimeMillis();
        if (latestVersion != null && now - lastCheck < CACHE_MILLIS) {
            callback.accept(isUpdateAvailable());
            return;
        }
        if (!running.compareAndSet(false, true)) {
            return;
        }
        plugin.getPlatform().runAsync(() -> {
            boolean available = false;
            try {
                fetchLatest();
                available = isUpdateAvailable();
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to check for updates: " + e.getMessage());
            } finally {
                running.set(false);
            }
            callback.accept(available);
        });
    }

    private void fetchLatest() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create("https://api.modrinth.com/v2/project/" + projectId + "/version").toURL().openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("User-Agent", "MrKronick/CustomTPA/" + currentVersion);
            if (connection.getResponseCode() != 200) {
                throw new IOException("HTTP " + connection.getResponseCode());
            }
            String body;
            try (InputStream in = connection.getInputStream()) {
                body = new String(in.readNBytes(MAX_RESPONSE_BYTES), StandardCharsets.UTF_8);
            }
            JsonArray versions = JsonParser.parseString(body).getAsJsonArray();
            for (JsonElement element : versions) {
                JsonObject object = element.getAsJsonObject();
                JsonElement type = object.get("version_type");
                if (type != null && !type.getAsString().equalsIgnoreCase("release")) {
                    continue;
                }
                JsonElement number = object.get("version_number");
                if (number != null) {
                    latestVersion = number.getAsString();
                    lastCheck = System.currentTimeMillis();
                    return;
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    public boolean isUpdateAvailable() {
        String latest = latestVersion;
        if (latest == null) {
            return false;
        }
        int[] current = parse(currentVersion);
        int[] remote = parse(latest);
        int length = Math.max(current.length, remote.length);
        for (int i = 0; i < length; i++) {
            int a = i < current.length ? current[i] : 0;
            int b = i < remote.length ? remote[i] : 0;
            if (b > a) {
                return true;
            }
            if (b < a) {
                return false;
            }
        }
        return false;
    }

    private static int[] parse(String version) {
        String[] parts = version.split("\\.");
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            Matcher matcher = LEADING_DIGITS.matcher(parts[i]);
            if (matcher.find()) {
                try {
                    numbers[i] = Integer.parseInt(matcher.group(1));
                } catch (NumberFormatException e) {
                    numbers[i] = 0;
                }
            }
        }
        return numbers;
    }

    public void notifyPlayer(Player player) {
        if (!plugin.getConfigManager().isUpdateCheckerEnabled()) {
            return;
        }
        check(hasUpdate -> {
            if (hasUpdate) {
                Component message = Component.text()
                        .append(Component.text("New version available ", TextColor.color(0xFFAA00)))
                        .append(Component.text("CustomTPA " + latestVersion + "! ", TextColor.color(0x55FFFF)))
                        .append(Component.text("Click here to open Modrinth", TextColor.color(0x55FF55))
                                .clickEvent(ClickEvent.openUrl("https://modrinth.com/plugin/customtpa")))
                        .build();
                MessageUtil.send(player, message);
            }
        });
    }

    public void notifyConsole() {
        if (!plugin.getConfigManager().isUpdateCheckerEnabled()) {
            return;
        }
        check(hasUpdate -> {
            if (hasUpdate) {
                plugin.getLogger().info("New version of CustomTPA is available: " + latestVersion);
                plugin.getLogger().info("Download at https://modrinth.com/plugin/customtpa");
            }
        });
    }
}
