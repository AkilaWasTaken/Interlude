package dev.glacierlabs.interlude.runtime.config;

import dev.glacierlabs.interlude.runtime.text.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;

public record Language(YamlConfiguration yaml) {
    public static Language read(ConfigFolder folder, String locale) throws IOException, InvalidConfigurationException {
        return new Language(folder.read("lang/" + locale + "/global.yml", "lang/en/global.yml"));
    }

    public Component get(String key, String... values) {
        String line = yaml.getString("messages." + key);
        for (int index = 0; index + 1 < values.length; index += 2) {
            line = line.replace(values[index], values[index + 1]);
        }
        return Text.color(line);
    }
}
