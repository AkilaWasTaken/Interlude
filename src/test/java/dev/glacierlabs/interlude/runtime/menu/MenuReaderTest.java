package dev.glacierlabs.interlude.runtime.menu;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuReaderTest {
    private static Menu read(String yaml) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        return MenuReader.read("test", configuration);
    }

    private static void fails(String expected, String yaml) {
        String message = assertThrows(InvalidConfigurationException.class, () -> read(yaml)).getMessage();
        assertTrue(message.contains(expected), message);
    }

    @Test
    void readsActionsAndDropsTheSlash() throws Exception {
        Menu menu = read("buttons: {go: {actions: ['player: /spawn', 'menu: home']}}");
        assertEquals("spawn", menu.button("go").actions().getFirst().value());
        assertTrue(menu.button("go").opensMenu());
        assertEquals(Menu.EXIT, menu.button("exit").id());
    }

    @Test
    void explainsMistakes() {
        fails("has to start with", "buttons: {go: {actions: ['spawn']}}");
        fails("isn't a field", "buttons: {go: {actions: ['player: msg {who} hi']}}");
        fails("last action", "buttons: {go: {actions: ['menu: home', 'player: spawn']}}");
        fails("either link or actions", "buttons: {go: {link: 'https://a.b', actions: ['player: spawn']}}");
        fails("https://", "buttons: {go: {link: 'file:///c'}}");
        fails("link must", "buttons: {go: {link: 'https://a.b/<name>'}}");
        fails("lowercase", "buttons: {Go: {text: hi}}");
        fails("called players", "buttons: {players: {text: hi}}");
        fails("needs actions", "players: {text: hi}");
        fails("isn't a field", "buttons: {go: {actions: ['player: msg {target} hi']}}");
        fails("a sound looks like", "sound: 'Ding Dong'");
        fails("called exit", "buttons: {exit: {text: hi}}");
        fails("columns", "columns: 0");
        fails("icon", "buttons: {go: {icon: 'Not An Icon'}}");
        fails("needs options", "fields: {a: {type: choice}}");
        fails("between min and max", "fields: {a: {type: slider, min: 1, max: 5, initial: 9}}");
        fails("already taken", "fields: {player: {type: text}}");
    }

    @Test
    void listsWhatThePauseScreenLeavesOut() throws Exception {
        Menu menu = read("body: ['Hi {player}']\nbuttons: {vip: {permission: vip}, all: {text: hi}}");
        assertEquals(List.of("button vip", "lines with placeholders"), menu.personalParts());
        assertEquals(List.of("the player list"), read("players: {actions: ['player: tpa {target}']}\nbuttons: {vip: {permission: vip, locked: 'VIP only'}}").personalParts());
    }
}
