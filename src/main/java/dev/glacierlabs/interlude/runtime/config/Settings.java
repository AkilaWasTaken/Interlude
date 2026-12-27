package dev.glacierlabs.interlude.runtime.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;

public record Settings(String locale, String pauseButton, String pauseText, String quickKey,
                       String command, List<String> aliases, String commandMenu, String joinMenu, JoinRule joinRule,
                       String webhook) {
    private static final String COMMAND = "[a-zA-Z0-9_-]+";

    public enum JoinRule { OFF, FIRST, CHANGED, ALWAYS }

    public static Settings read(ConfigFolder folder) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = folder.read("settings.yml", "settings.yml");
        String locale = yaml.getString("locale").trim().toLowerCase(Locale.ROOT);
        if (!locale.matches("[a-z0-9_-]+")) {
            throw new InvalidConfigurationException("settings.yml: locale must be a folder name such as en");
        }
        String webhook = yaml.getString("discord.webhook").trim();
        if (!webhook.isEmpty() && !isLink(webhook)) {
            throw new InvalidConfigurationException("settings.yml: discord.webhook has to be a link");
        }
        JoinRule rule;
        try {
            String when = yaml.getString("join.when");
            rule = when.equals("false") ? JoinRule.OFF : JoinRule.valueOf(when.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException("settings.yml: join.when must be off, first, changed or always");
        }
        String command = yaml.getString("command.name").toLowerCase(Locale.ROOT);
        List<String> aliases = yaml.getStringList("command.aliases");
        if (!command.matches(COMMAND)) {
            throw new InvalidConfigurationException("settings.yml: command.name must be one word without a slash");
        }
        if (!aliases.stream().allMatch(alias -> alias.matches(COMMAND))) {
            throw new InvalidConfigurationException("settings.yml: command.aliases must be single words without a slash");
        }
        return new Settings(locale,
                yaml.getBoolean("pause-button.enabled") ? yaml.getString("pause-button.menu") : "",
                yaml.getString("pause-button.text"),
                yaml.getBoolean("quick-key.enabled") ? yaml.getString("quick-key.menu") : "",
                command, aliases, yaml.getString("command.menu"),
                yaml.getString("join.menu"), rule, webhook);
    }

    public static boolean isLink(String text) {
        try {
            URI link = new URI(text);
            return link.getHost() != null && List.of("http", "https").contains(link.getScheme());
        } catch (URISyntaxException exception) {
            return false;
        }
    }
}
