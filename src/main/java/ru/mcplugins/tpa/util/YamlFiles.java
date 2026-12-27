package ru.mcplugins.tpa.util;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public final class YamlFiles {

    private YamlFiles() {
    }

    public static void save(YamlConfiguration config, File file) throws IOException {
        File folder = file.getParentFile();
        File temp = new File(folder, file.getName() + ".tmp");
        config.save(temp);
        if (file.exists()) {
            Files.copy(file.toPath(), new File(folder, file.getName() + ".bak").toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
