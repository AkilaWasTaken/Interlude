package dev.glacierlabs.interlude.runtime.menu;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FieldTest {
    private static Field field(String yaml) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString("fields: {a: " + yaml + "}");
        return MenuReader.read("test", configuration).fields().get("a");
    }

    @Test
    void textIsCleanedBeforeItReachesACommand() throws Exception {
        Field field = field("{type: text, max-length: 20}");
        assertEquals("hi there", field.check(" hi\n\u0000there\u00A7 ").value());
        assertEquals("form.required", field.check("  \n ").problem());
        assertEquals("form.required", field.check(null).problem());
        assertEquals("form.invalid", field.check("x".repeat(21)).problem());
    }

    @Test
    void oneWordKeepsExtraArgumentsAndSelectorsOut() throws Exception {
        Field field = field("{type: text, one-word: true}");
        assertEquals("Notch_1", field.check("Notch_1").value());
        assertEquals("form.one-word", field.check("Notch 30d").problem());
        assertEquals("form.one-word", field.check("Notch\u00A030d").problem());
        assertEquals("form.one-word", field.check("@a").problem());
    }

    @Test
    void choicesSlidersAndTogglesOnlyTakeWhatTheMenuOffers() throws Exception {
        Field choice = field("{type: choice, options: {bug: Bug}}");
        assertEquals("bug", choice.check("bug").value());
        assertEquals("form.invalid", choice.check("op me").problem());

        Field slider = field("{type: slider, min: 0, max: 5}");
        assertEquals("3", slider.check(3F).value());
        assertEquals("form.invalid", slider.check(6F).problem());
        assertEquals("form.invalid", slider.check(Float.NaN).problem());

        Field toggle = field("{type: toggle, checked: 'loud', unchecked: ''}");
        assertEquals("loud", toggle.check(true).value());
        assertNull(toggle.check(false).problem());
        assertEquals("form.invalid", toggle.check("yes").problem());
    }
}
