package dev.glacierlabs.interlude.runtime.text;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {
    public static final Pattern TOKEN = Pattern.compile("\\{([a-z0-9_-]+)}");
    private static final Pattern PERSONAL = Pattern.compile("%[^%\\s]+%|\\{(?:player|online)}");
    private static final Pattern CODE = Pattern.compile("&(#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();
    private static final MiniMessage TAGS = MiniMessage.builder().tags(TagResolver.resolver(StandardTags.color(),
            StandardTags.decorations(), StandardTags.gradient(), StandardTags.rainbow(), StandardTags.reset(),
            StandardTags.keybind(), StandardTags.sprite(), StandardTags.sequentialHead())).build();
    private static final Map<Character, String> NAMES = Map.ofEntries(Map.entry('0', "black"), Map.entry('1', "dark_blue"),
            Map.entry('2', "dark_green"), Map.entry('3', "dark_aqua"), Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"), Map.entry('7', "gray"), Map.entry('8', "dark_gray"), Map.entry('9', "blue"),
            Map.entry('a', "green"), Map.entry('b', "aqua"), Map.entry('c', "red"), Map.entry('d', "light_purple"),
            Map.entry('e', "yellow"), Map.entry('f', "white"), Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"), Map.entry('n', "underlined"), Map.entry('o', "italic"), Map.entry('r', "reset"));

    private Text() {
    }

    public static Component color(String text) {
        Component legacy = LEGACY.deserialize(text.replace('\u00A7', '&'));
        if (text.indexOf('<') < 0) {
            return legacy;
        }
        return TAGS.deserialize(CODE.matcher(LEGACY.serialize(legacy)).replaceAll(match -> {
            String code = match.group(1);
            String tag = code.length() > 1 ? "<" + code + ">" : "<" + NAMES.get(Character.toLowerCase(code.charAt(0))) + ">";
            return "klmno".contains(code.toLowerCase(Locale.ROOT)) ? tag : "<reset>" + tag;
        }));
    }

    public static String plain(String text) {
        return plain(color(text));
    }

    public static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    public static boolean isPersonal(String text) {
        return PERSONAL.matcher(text).find();
    }

    public static String resolve(Player player, String text) {
        if (player == null) {
            return PERSONAL.matcher(text).replaceAll("");
        }
        String resolved = text;
        if (text.indexOf('%') >= 0 && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            resolved = PlaceholderAPI.setPlaceholders(player, text);
        }
        return resolved.replace("{player}", player.getName())
                .replace("{online}", Integer.toString(Bukkit.getOnlinePlayers().size()));
    }

    public static String fill(String template, Map<String, String> answers) {
        return TOKEN.matcher(template).replaceAll(match ->
                Matcher.quoteReplacement(answers.getOrDefault(match.group(1), match.group())));
    }

    public static Component fill(Component template, Map<String, String> answers) {
        return template.replaceText(TextReplacementConfig.builder().match(TOKEN).replacement((match, original) -> {
            String answer = answers.get(match.group(1));
            return answer == null ? original : Component.text(answer);
        }).build());
    }
}
