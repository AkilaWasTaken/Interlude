package dev.glacierlabs.interlude.runtime.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutboxTest {
    @Test
    void aFormCannotPingADiscordOrBreakTheMessage() {
        JsonObject body = JsonParser.parseString(Outbox.body("\"}, @everyone " + "x".repeat(3000))).getAsJsonObject();
        assertTrue(body.get("content").getAsString().startsWith("\"}, @everyone "));
        assertEquals(2000, body.get("content").getAsString().length());
        assertEquals(0, body.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
    }
}
