package dev.glacierlabs.interlude.runtime.menu;

import dev.glacierlabs.interlude.runtime.config.ConfigFolder;
import dev.glacierlabs.interlude.runtime.config.Language;
import dev.glacierlabs.interlude.runtime.config.Settings;
import dev.glacierlabs.interlude.runtime.text.Text;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BundledFilesTest {
    @TempDir
    Path root;

    @Test
    void bundledMenusLoadWithoutProblems() throws Exception {
        ConfigFolder folder = new ConfigFolder(root);
        MenuFolder read = MenuFolder.read(folder);
        Settings settings = Settings.read(folder);

        assertEquals(List.of(), read.problems());
        assertEquals(MenuFolder.BUNDLED.size(), read.menus().size());
        for (String id : List.of(settings.pauseButton(), settings.quickKey(), settings.commandMenu())) {
            assertTrue(read.menus().containsKey(id), id);
        }
    }

    @Test
    void deletedMenusStayDeletedAndABrokenOneDoesNotStopTheRest() throws Exception {
        ConfigFolder folder = new ConfigFolder(root);
        MenuFolder.read(folder);
        Files.delete(root.resolve("menus/links.yml"));
        Files.writeString(root.resolve("menus/rules.yml"), "title: [");

        MenuFolder read = MenuFolder.read(folder);

        assertFalse(read.menus().containsKey("links"));
        assertTrue(read.menus().containsKey("contact"));
        assertTrue(read.problems().stream().anyMatch(problem -> problem.startsWith("menus/rules.yml:")));
        assertTrue(read.problems().contains("menus/home.yml: opens menu links, which didn't load"));
    }

    @Test
    void aLanguageWithoutItsOwnFilesFallsBackToEnglish() throws Exception {
        Language language = Language.read(new ConfigFolder(root), "de");
        assertFalse(language.yaml().getString("messages.no-permission", "").isEmpty());
    }

    @Test
    void messagesATranslationLacksComeFromEnglish() throws Exception {
        Files.createDirectories(root.resolve("lang/de"));
        Files.writeString(root.resolve("lang/de/global.yml"), "messages: {close: 'Zu'}");
        Language language = Language.read(new ConfigFolder(root), "de");

        assertEquals("Zu", Text.plain(language.get("close")));
        assertFalse(Text.plain(language.get("no-permission")).isBlank());
        assertFalse(Text.plain(language.get("confirm.accept")).isBlank());
    }

    @Test
    void everyMessageTheCodeUsesExists() throws Exception {
        Language language = Language.read(new ConfigFolder(root), "en");
        Pattern key = Pattern.compile("(?:language\\(\\)|language)\\.get\\(\"([a-z.-]+)\"|say\\(context, \"([a-z.-]+)\"|Answer\\.bad\\(\"([a-z.-]+)\"");
        int found = 0;
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
            for (Path source : sources.filter(file -> file.toString().endsWith(".java")).toList()) {
                Matcher matcher = key.matcher(Files.readString(source));
                while (matcher.find()) {
                    String name = matcher.group(1) != null ? matcher.group(1) : matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
                    if (!name.endsWith(".")) {
                        assertTrue(language.yaml().isString("messages." + name), name);
                        found++;
                    }
                }
            }
        }
        assertTrue(found > 10);
    }
}
