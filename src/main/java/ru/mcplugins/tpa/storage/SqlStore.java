package ru.mcplugins.tpa.storage;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;

public class SqlStore implements DataStore {

    private static final String VALUE = "v";

    private final Driver driver;
    private final String url;
    private final Properties properties;
    private final String table;
    private final File folder;
    private final Logger logger;
    private final Map<String, Map<String, String>> snapshots = new HashMap<>();

    public SqlStore(Driver driver, String url, Properties properties, String table, boolean mysql, File folder, Logger logger) throws SQLException {
        this.driver = driver;
        this.url = url;
        this.properties = properties;
        this.table = table;
        this.folder = folder;
        this.logger = logger;
        String key = mysql ? "VARCHAR(191) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin" : "VARCHAR(191)";
        String content = mysql ? "MEDIUMTEXT" : "TEXT";
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table + " (store VARCHAR(32) NOT NULL, entry_key " + key
                    + " NOT NULL, content " + content + " NOT NULL, PRIMARY KEY (store, entry_key))");
        }
    }

    private Connection connect() throws SQLException {
        Connection connection = driver.connect(url, properties);
        if (connection == null) {
            throw new SQLException("The database driver rejected the address " + url);
        }
        return connection;
    }

    @Override
    public synchronized YamlConfiguration load(String name) {
        try {
            Map<String, String> rows = read(name);
            File file = new File(folder, name + ".yml");
            File restored = new File(folder, "backup/" + name + ".restored");
            if (file.exists() && (rows.isEmpty() || restored.exists())) {
                YamlConfiguration imported = importFile(name, file, rows);
                restored.delete();
                return imported;
            }
            if (file.exists()) {
                logger.warning(file.getName() + " is ignored because the database already has data.");
            }
            YamlConfiguration data = new YamlConfiguration();
            for (Map.Entry<String, String> row : rows.entrySet()) {
                YamlConfiguration entry = new YamlConfiguration();
                entry.loadFromString(row.getValue());
                ConfigurationSection section = entry.getConfigurationSection(VALUE);
                if (section != null) {
                    copy(section, data.createSection(row.getKey()));
                } else {
                    data.set(row.getKey(), entry.get(VALUE));
                }
            }
            snapshots.put(name, rows);
            backup(name, data);
            return data;
        } catch (SQLException | InvalidConfigurationException e) {
            throw new IllegalStateException("Could not load " + name + " from the database: " + e.getMessage(), e);
        }
    }

    private YamlConfiguration importFile(String name, File file, Map<String, String> rows) {
        YamlConfiguration data = new YamlConfiguration();
        try {
            data.load(file);
            snapshots.put(name, rows);
            save(name, data);
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("Could not import " + file.getName() + ": " + e.getMessage(), e);
        }
        try {
            Files.move(file.toPath(), new File(folder, file.getName() + ".imported").toPath(), StandardCopyOption.REPLACE_EXISTING);
            logger.info(file.getName() + " was imported into the database.");
        } catch (IOException e) {
            logger.warning(file.getName() + " was imported, but could not be renamed: " + e.getMessage());
        }
        return data;
    }

    private Map<String, String> read(String name) throws SQLException {
        Map<String, String> rows = new HashMap<>();
        try (Connection connection = connect();
             PreparedStatement query = connection.prepareStatement("SELECT entry_key, content FROM " + table + " WHERE store = ?")) {
            query.setString(1, name);
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) {
                    rows.put(result.getString(1), result.getString(2));
                }
            }
        }
        return rows;
    }

    @Override
    public synchronized void save(String name, YamlConfiguration data) throws IOException {
        Map<String, String> current = new HashMap<>();
        for (String key : data.getKeys(false)) {
            YamlConfiguration entry = new YamlConfiguration();
            ConfigurationSection section = data.getConfigurationSection(key);
            if (section != null) {
                copy(section, entry.createSection(VALUE));
            } else {
                entry.set(VALUE, data.get(key));
            }
            current.put(key, entry.saveToString());
        }
        Map<String, String> previous = snapshots.getOrDefault(name, new HashMap<>());
        if (current.equals(previous)) {
            return;
        }
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + table + " WHERE store = ? AND entry_key = ?");
                 PreparedStatement insert = connection.prepareStatement("INSERT INTO " + table + " (store, entry_key, content) VALUES (?, ?, ?)")) {
                for (String key : previous.keySet()) {
                    if (!current.containsKey(key)) {
                        remove(delete, name, key);
                    }
                }
                for (Map.Entry<String, String> row : current.entrySet()) {
                    if (row.getValue().equals(previous.get(row.getKey()))) {
                        continue;
                    }
                    remove(delete, name, row.getKey());
                    insert.setString(1, name);
                    insert.setString(2, row.getKey());
                    insert.setString(3, row.getValue());
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IOException(e.getMessage(), e);
        }
        snapshots.put(name, current);
        backup(name, data);
    }

    private void backup(String name, YamlConfiguration data) {
        File target = new File(folder, "backup/" + name + ".yml");
        try {
            Files.createDirectories(target.getParentFile().toPath());
            YamlFiles.save(data, target);
        } catch (IOException e) {
            logger.warning("Could not write the backup of " + name + ": " + e.getMessage());
        }
    }

    private static void remove(PreparedStatement delete, String name, String key) throws SQLException {
        delete.setString(1, name);
        delete.setString(2, key);
        delete.executeUpdate();
    }

    private static void copy(ConfigurationSection from, ConfigurationSection to) {
        for (String key : from.getKeys(false)) {
            ConfigurationSection child = from.getConfigurationSection(key);
            if (child != null) {
                copy(child, to.createSection(key));
            } else {
                to.set(key, from.get(key));
            }
        }
    }
}
