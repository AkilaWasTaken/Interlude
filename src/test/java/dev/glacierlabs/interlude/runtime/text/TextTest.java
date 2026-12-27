package dev.glacierlabs.interlude.runtime.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextTest {
    @Test
    void answersCannotFillOtherTokensOrAddColours() {
        Map<String, String> answers = Map.of("a", "{b}", "b", "&cred $1");
        assertEquals("say {b} &cred $1 {c}", Text.fill("say {a} {b} {c}", answers));

        Component line = Text.fill(Text.color("&#A0B4C8{b}"), answers);
        assertEquals("&cred $1", PlainTextComponentSerializer.plainText().serialize(line));
        assertTrue(LegacyComponentSerializer.builder().character('&').hexColors().build().serialize(line).startsWith("&#a0b4c8"));
    }

    @Test
    void tagsMixWithColourCodesButCannotClick() {
        Component text = Text.color("&#A0B4C8&lhi <gradient:#000000:#ffffff>fade</gradient> <3 \u00A7cred<click:run_command:'/op me'>x");
        assertEquals("hi fade <3 red<click:run_command:'/op me'>x", Text.plain(text));
        assertFalse(GsonComponentSerializer.gson().serialize(text).contains("click_event"));
        assertEquals(Text.color("&#A0B4C8&lhi &fyou").compact(), Text.color("&#A0B4C8&lhi &fyou<reset>").compact());
    }

    @Test
    void placeholdersAreCutWhenNobodyIsLooking() {
        assertTrue(Text.isPersonal("%vault_eco_balance%"));
        assertTrue(Text.isPersonal("hi {player}"));
        assertEquals("hi  100% sure", Text.resolve(null, "hi {player} 100% sure"));
    }
}
