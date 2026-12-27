package dev.glacierlabs.interlude.runtime.menu;

import dev.glacierlabs.interlude.runtime.config.ConfigFolder;
import org.bukkit.configuration.InvalidConfigurationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Stream;

public record MenuFolder(Map<String, Menu> menus, List<String> problems) {
    public static final List<String> BUNDLED = List.of("home", "welcome", "start", "rules", "players", "contact", "links");

    public static MenuFolder read(ConfigFolder folder) throws IOException {
        Path path = folder.root().resolve("menus");
        if (Files.notExists(path)) {
            for (String id : BUNDLED) {
                folder.copy("menus/" + id + ".yml", "menus/" + id + ".yml");
            }
        }
        List<Path> files;
        try (Stream<Path> found = Files.list(path)) {
            files = found.filter(file -> file.toString().endsWith(".yml")).sorted().toList();
        }
        Map<String, Menu> menus = new TreeMap<>();
        List<String> problems = new ArrayList<>();
        for (Path file : files) {
            String name = file.getFileName().toString();
            String id = name.substring(0, name.length() - ".yml".length());
            try {
                menus.put(id, MenuReader.read(id, ConfigFolder.parse(file)));
            } catch (IOException | InvalidConfigurationException exception) {
                problems.add("menus/" + name + ": " + exception.getMessage());
            }
        }
        menus.values().forEach(menu -> Stream.concat(menu.buttons().values().stream(),
                        Stream.of(menu.exit(), menu.players()).filter(Objects::nonNull))
                .flatMap(button -> button.actions().stream())
                .filter(action -> action.type() == Menu.Action.Type.MENU && !menus.containsKey(action.value()))
                .forEach(action -> problems.add("menus/" + menu.id() + ".yml: opens menu " + action.value() + ", which didn't load")));
        return new MenuFolder(menus, problems);
    }
}
