package dev.glacierlabs.interlude.runtime.menu;

import dev.glacierlabs.interlude.runtime.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

public record Menu(String id, String title, String permission, boolean escape, String sound, int columns, int buttonWidth,
                   int bodyWidth, List<Line> body, Map<String, Field> fields, Map<String, Button> buttons,
                   Button players, Button exit) {
    public static final String EXIT = "exit";
    public static final String PLAYERS = "players";
    public static final String TARGET = "target";

    public record Line(String item, String text) {
    }

    public record Button(String id, String text, String hover, String icon, String permission, String locked,
                         String confirm, int width, int cooldown, String link, List<Action> actions) {
        public boolean uses(Field field) {
            return actions.stream().anyMatch(action -> action.tokens().contains(field.id()));
        }

        public boolean opensMenu() {
            return !actions.isEmpty() && actions.getLast().type() == Action.Type.MENU;
        }
    }

    public record Action(Type type, String value) {
        public enum Type { PLAYER, CONSOLE, MESSAGE, BROADCAST, STAFF, DISCORD, SOUND, SERVER, MENU }

        public List<String> tokens() {
            List<String> found = new ArrayList<>();
            Matcher matcher = Text.TOKEN.matcher(value);
            while (matcher.find()) {
                found.add(matcher.group(1));
            }
            return found;
        }
    }

    public Button button(String button) {
        return button.equals(EXIT) ? exit : button.equals(PLAYERS) ? players : buttons.get(button);
    }

    public List<String> personalParts() {
        List<String> parts = new ArrayList<>();
        buttons.values().stream().filter(button -> !button.permission().isEmpty() && button.locked().isEmpty())
                .forEach(button -> parts.add("button " + button.id()));
        if (body.stream().anyMatch(line -> Text.isPersonal(line.text()))) {
            parts.add("lines with placeholders");
        }
        if (players != null) {
            parts.add("the player list");
        }
        return parts;
    }
}
