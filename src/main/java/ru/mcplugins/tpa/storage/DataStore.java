package ru.mcplugins.tpa.storage;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;

public interface DataStore {

    YamlConfiguration load(String name);

    void save(String name, YamlConfiguration data) throws IOException;
}
