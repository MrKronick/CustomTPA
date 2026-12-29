package ru.mcplugins.tpa.storage;

import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.logging.Logger;

public class YamlStore implements DataStore {

    private final File folder;
    private final Logger logger;

    public YamlStore(File folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    @Override
    public YamlConfiguration load(String name) {
        File file = new File(folder, name + ".yml");
        File backup = new File(folder, "backup/" + name + ".yml");
        if (!file.exists() && backup.exists()) {
            try {
                Files.move(backup.toPath(), file.toPath());
                Files.writeString(new File(folder, "backup/" + name + ".restored").toPath(), "");
                logger.info(name + ".yml was restored from the database backup.");
            } catch (IOException e) {
                throw new IllegalStateException("Could not restore " + name + ".yml: " + e.getMessage(), e);
            }
        }
        return file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    @Override
    public void save(String name, YamlConfiguration data) throws IOException {
        YamlFiles.save(data, new File(folder, name + ".yml"));
    }
}
