package dev.glacierlabs.interlude.runtime.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {
    @TempDir
    Path root;

    private Settings read(String yaml) throws Exception {
        Files.writeString(root.resolve("settings.yml"), yaml);
        return Settings.read(new ConfigFolder(root));
    }

    private void fails(String expected, String yaml) {
        String message = assertThrows(InvalidConfigurationException.class, () -> read(yaml)).getMessage();
        assertTrue(message.contains(expected), message);
    }

    @Test
    void missingSettingsUseTheBundledOnes() throws Exception {
        Settings settings = read("locale: en");
        assertEquals("menu", settings.command());
        assertEquals("home", settings.pauseButton());
    }

    @Test
    void explainsMistakes() {
        fails("locale", "locale: '../en'");
        fails("join.when", "join: {when: sometimes}");
        fails("command.name", "command: {name: /menu}");
        fails("command.aliases", "command: {aliases: ['server menu']}");
        fails("discord.webhook", "discord: {webhook: 'discord.com/api'}");
    }

    @Test
    void aBrokenWebhookIsRefusedWithoutPrintingIt() {
        String message = assertThrows(InvalidConfigurationException.class,
                () -> read("discord: {webhook: 'https://discord.com/api/webhooks/1/<secret>'}")).getMessage();
        assertFalse(message.contains("secret"), message);
    }
}
