package ru.mcplugins.tpa.storage;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Properties;
import java.util.logging.Logger;

public final class Storages {

    private Storages() {
    }

    public static DataStore open(File folder, Logger logger) throws SQLException {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File(folder, "config.yml"));
        String type = config.getString("storage.type", "yaml").trim().toLowerCase(Locale.ROOT);
        if (type.equals("yaml")) {
            return new YamlStore(folder, logger);
        }
        String host = config.getString("storage.host", "localhost");
        String database = config.getString("storage.database", "customtpa");
        String parameters = config.getString("storage.parameters", "");
        String table = config.getString("storage.table-prefix", "customtpa_").replaceAll("[^A-Za-z0-9_]", "") + "data";
        Properties properties = new Properties();
        String driver;
        String url;
        switch (type) {
            case "sqlite" -> {
                driver = "org.sqlite.JDBC";
                url = "jdbc:sqlite:" + new File(folder, "data.db").getAbsolutePath();
            }
            case "h2" -> {
                driver = "org.h2.Driver";
                url = "jdbc:h2:file:" + new File(folder, "data-h2").getAbsolutePath();
            }
            case "mysql" -> {
                driver = "com.mysql.cj.jdbc.Driver";
                url = "jdbc:mysql://" + host + ":" + config.getInt("storage.port", 3306) + "/" + database;
                properties.setProperty("connectTimeout", "5000");
                properties.setProperty("socketTimeout", "10000");
            }
            case "postgresql", "postgres" -> {
                driver = "org.postgresql.Driver";
                url = "jdbc:postgresql://" + host + ":" + config.getInt("storage.port", 5432) + "/" + database;
                properties.setProperty("connectTimeout", "5");
                properties.setProperty("socketTimeout", "10");
            }
            default -> throw new SQLException("Unknown storage.type: " + type);
        }
        boolean remote = !type.equals("sqlite") && !type.equals("h2");
        if (remote) {
            properties.setProperty("user", config.getString("storage.username", "root"));
            properties.setProperty("password", config.getString("storage.password", ""));
            if (!parameters.isBlank()) {
                url += "?" + parameters;
            }
        }
        return new SqlStore(load(driver), url, properties, table, type.equals("mysql"), folder, logger);
    }

    private static Driver load(String name) throws SQLException {
        try {
            return (Driver) Class.forName(name, true, Storages.class.getClassLoader()).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new SQLException("Database driver is not available: " + name, e);
        }
    }
}
