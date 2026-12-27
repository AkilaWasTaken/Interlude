package dev.glacierlabs.interlude.runtime.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public record ConfigFolder(Path root) {
    public YamlConfiguration read(String name, String fallback) throws IOException, InvalidConfigurationException {
        if (Files.notExists(root.resolve(name))) {
            copy(ConfigFolder.class.getResource("/" + name) == null ? fallback : name, name);
        }
        YamlConfiguration yaml = parse(root.resolve(name));
        try (InputStream stream = bundled(fallback)) {
            yaml.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8)));
        }
        return yaml;
    }

    public void copy(String resource, String name) throws IOException {
        Path target = root.resolve(name);
        Files.createDirectories(target.getParent());
        try (InputStream stream = bundled(resource)) {
            Files.copy(stream, target);
        }
    }

    public static YamlConfiguration parse(Path file) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(Files.readString(file));
        return yaml;
    }

    private static InputStream bundled(String resource) throws IOException {
        InputStream stream = ConfigFolder.class.getResourceAsStream("/" + resource);
        if (stream == null) {
            throw new FileNotFoundException(resource + " is missing from the jar");
        }
        return stream;
    }
}
