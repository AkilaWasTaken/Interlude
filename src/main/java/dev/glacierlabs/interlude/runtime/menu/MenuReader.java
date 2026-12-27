package dev.glacierlabs.interlude.runtime.menu;

import dev.glacierlabs.interlude.runtime.config.Settings;
import dev.glacierlabs.interlude.runtime.menu.Menu.Action;
import dev.glacierlabs.interlude.runtime.menu.Menu.Button;
import dev.glacierlabs.interlude.runtime.menu.Menu.Line;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MenuReader {
    static final String ID = "[a-z0-9_-]+";
    private static final int MAX_WIDTH = 1024;

    private MenuReader() {
    }

    public static Menu read(String id, ConfigurationSection yaml) throws InvalidConfigurationException {
        checkId(id, "the file name");
        Map<String, Field> fields = new LinkedHashMap<>();
        for (ConfigurationSection section : children(yaml, "fields")) {
            fields.put(section.getName(), field(section));
        }
        Map<String, Button> buttons = new LinkedHashMap<>();
        for (ConfigurationSection section : children(yaml, "buttons")) {
            if (section.getName().equals(Menu.EXIT) || section.getName().equals(Menu.PLAYERS)) {
                throw new InvalidConfigurationException("a button can't be called " + section.getName()
                        + ", use the " + section.getName() + " section");
            }
            buttons.put(section.getName(), button(section, fields));
        }
        ConfigurationSection players = yaml.getConfigurationSection("players");
        require(players == null || !players.getStringList("actions").isEmpty(), "players: needs actions");
        ConfigurationSection exit = yaml.getConfigurationSection("exit");
        return new Menu(id, yaml.getString("title", id), yaml.getString("permission", ""),
                yaml.getBoolean("escape", true), sound("sound", yaml.getString("sound", "")),
                number(yaml, "columns", 2, 1, 10), number(yaml, "button-width", 150, 1, MAX_WIDTH),
                number(yaml, "body-width", 300, 1, MAX_WIDTH), body(yaml), fields, buttons,
                players == null ? null : button(players, fields), exit == null
                ? new Button(Menu.EXIT, "", "", "", "", "", "", 0, 0, "", List.of()) : button(exit, fields));
    }

    private static List<Line> body(ConfigurationSection yaml) throws InvalidConfigurationException {
        List<Line> body = new ArrayList<>();
        for (Object entry : yaml.getList("body", List.of())) {
            if (entry instanceof Map<?, ?> map) {
                Object item = map.get("item");
                Object text = map.get("text");
                if (item == null) {
                    throw new InvalidConfigurationException("body: a line with text: also needs item:");
                }
                body.add(new Line(item.toString().toLowerCase(Locale.ROOT), text == null ? "" : text.toString()));
            } else {
                body.add(new Line("", String.valueOf(entry)));
            }
        }
        return body;
    }

    private static Button button(ConfigurationSection yaml, Map<String, Field> fields) throws InvalidConfigurationException {
        String where = yaml.getCurrentPath();
        String link = yaml.getString("link", "");
        if (!link.isEmpty() && !Settings.isLink(link)) {
            throw new InvalidConfigurationException(where + ": link must be a full address such as https://example.com");
        }
        List<Action> actions = new ArrayList<>();
        for (String line : yaml.getStringList("actions")) {
            Action action = action(where, line);
            for (String token : action.tokens()) {
                if (!fields.containsKey(token) && !token.equals("player") && !token.equals("online")
                        && !(token.equals(Menu.TARGET) && yaml.getName().equals(Menu.PLAYERS))) {
                    throw new InvalidConfigurationException(where + ": {" + token + "} isn't a field of this menu");
                }
            }
            if (!actions.isEmpty() && actions.getLast().type() == Action.Type.MENU) {
                throw new InvalidConfigurationException(where + ": menu: has to be the last action");
            }
            actions.add(action);
        }
        if (!link.isEmpty() && !actions.isEmpty()) {
            throw new InvalidConfigurationException(where + ": use either link or actions, the game can't do both");
        }
        String icon = yaml.getString("icon", "").toLowerCase(Locale.ROOT);
        if (!icon.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]*")) {
            throw new InvalidConfigurationException(where + ": icon must look like item/compass_00 or block/ice");
        }
        return new Button(yaml.getName(), yaml.getString("text", ""), yaml.getString("hover", ""), icon,
                yaml.getString("permission", ""), yaml.getString("locked", ""), yaml.getString("confirm", ""),
                number(yaml, "width", 0, 0, MAX_WIDTH), number(yaml, "cooldown", 0, 0, Integer.MAX_VALUE), link, actions);
    }

    private static String sound(String where, String name) throws InvalidConfigurationException {
        String sound = name.trim().toLowerCase(Locale.ROOT);
        require(sound.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]*"), where + ": a sound looks like block.note_block.bell");
        return sound;
    }

    private static Action action(String where, String line) throws InvalidConfigurationException {
        int colon = line.indexOf(':');
        String value = colon < 0 ? "" : line.substring(colon + 1).trim();
        try {
            Action.Type type = Action.Type.valueOf(line.substring(0, Math.max(colon, 0)).trim().toUpperCase(Locale.ROOT));
            boolean command = type == Action.Type.PLAYER || type == Action.Type.CONSOLE;
            if (value.isEmpty() && type != Action.Type.MESSAGE) {
                throw new InvalidConfigurationException(where + ": nothing after " + line.trim());
            }
            if (type == Action.Type.SOUND) {
                value = sound(where, value);
            }
            return new Action(type, command && value.startsWith("/") ? value.substring(1) : value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException(where + ": \"" + line
                    + "\" has to start with player:, console:, message:, broadcast:, staff:, discord:, sound:, server: or menu:");
        }
    }

    private static Field field(ConfigurationSection yaml) throws InvalidConfigurationException {
        String where = yaml.getCurrentPath();
        String id = yaml.getName();
        if (List.of("player", "online", Menu.TARGET).contains(id)) {
            throw new InvalidConfigurationException(where + ": {" + id + "} is already taken, use another name");
        }
        Field.Type type;
        try {
            type = Field.Type.valueOf(yaml.getString("type", "text").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException(where + ": type must be text, choice, slider or toggle");
        }
        Map<String, String> options = new LinkedHashMap<>();
        ConfigurationSection choices = yaml.getConfigurationSection("options");
        if (choices != null) {
            choices.getKeys(false).forEach(key -> options.put(key, choices.getString(key, key)));
        }
        String initial = yaml.getString("initial", "");
        int maxLength = number(yaml, "max-length", 100, 1, 2000);
        float min = (float) yaml.getDouble("min", 1);
        float max = (float) yaml.getDouble("max", 10);
        float step = (float) yaml.getDouble("step", 1);
        switch (type) {
            case TEXT -> require(initial.length() <= maxLength, where + ": initial is longer than max-length");
            case CHOICE -> {
                require(!options.isEmpty(), where + ": a choice needs options");
                initial = initial.isEmpty() ? options.keySet().iterator().next() : initial;
                require(options.containsKey(initial), where + ": initial isn't one of the options");
            }
            case SLIDER -> {
                require(min < max && step > 0, where + ": min must be below max, and step above 0");
                float start = (float) yaml.getDouble("initial", min);
                require(start >= min && start <= max, where + ": initial must be between min and max");
                initial = Float.toString(start);
            }
            case TOGGLE -> initial = Boolean.toString(yaml.getBoolean("initial"));
        }
        return new Field(id, type, yaml.getString("label", id), initial, yaml.getBoolean("required", true),
                yaml.getBoolean("one-word"), maxLength, number(yaml, "lines", 1, 1, 20), min, max, step, options,
                yaml.getString("checked", "true"), yaml.getString("unchecked", "false"));
    }

    private static List<ConfigurationSection> children(ConfigurationSection yaml, String path) throws InvalidConfigurationException {
        ConfigurationSection parent = yaml.getConfigurationSection(path);
        List<ConfigurationSection> children = new ArrayList<>();
        if (parent != null) {
            for (String key : parent.getKeys(false)) {
                checkId(key, path + "." + key);
                ConfigurationSection child = parent.getConfigurationSection(key);
                require(child != null, path + "." + key + ": needs settings below it");
                children.add(child);
            }
        }
        return children;
    }

    private static int number(ConfigurationSection yaml, String key, int fallback, int min, int max) throws InvalidConfigurationException {
        int value = yaml.getInt(key, fallback);
        require(value >= min && value <= max, key + " must be between " + min + " and " + max);
        return value;
    }

    private static void checkId(String id, String where) throws InvalidConfigurationException {
        require(id.matches(ID), where + ": use only lowercase letters, numbers, - and _");
    }

    private static void require(boolean condition, String problem) throws InvalidConfigurationException {
        if (!condition) {
            throw new InvalidConfigurationException(problem);
        }
    }
}
