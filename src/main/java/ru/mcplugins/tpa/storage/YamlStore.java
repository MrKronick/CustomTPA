package ru.mcplugins.tpa.storage;

import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcplugins.tpa.util.YamlFiles;

import java.io.File;
import java.io.IOException;

public class YamlStore implements DataStore {

    private final File folder;

    public YamlStore(File folder) {
        this.folder = folder;
    }

    @Override
    public YamlConfiguration load(String name) {
        File file = new File(folder, name + ".yml");
        return file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    @Override
    public void save(String name, YamlConfiguration data) throws IOException {
        YamlFiles.save(data, new File(folder, name + ".yml"));
    }
}
