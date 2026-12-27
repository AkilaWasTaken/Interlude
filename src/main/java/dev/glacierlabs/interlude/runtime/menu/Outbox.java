package dev.glacierlabs.interlude.runtime.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.plugin.Plugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class Outbox {
    private static final int MAX_LENGTH = 2000;
    private final Plugin plugin;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    Outbox(Plugin plugin) {
        this.plugin = plugin;
    }

    void send(String webhook, String text) {
        if (webhook.isEmpty() || text.isBlank()) {
            return;
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(webhook)).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body(text))).build();
        client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, error) -> {
            if (error != null) {
                plugin.getLogger().warning("Discord couldn't be reached: " + error.getClass().getSimpleName());
            } else if (response.statusCode() >= 300) {
                plugin.getLogger().warning("Discord refused a message with status " + response.statusCode());
            }
        });
    }

    static String body(String text) {
        JsonObject mentions = new JsonObject();
        mentions.add("parse", new JsonArray());
        JsonObject body = new JsonObject();
        body.addProperty("content", text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text);
        body.add("allowed_mentions", mentions);
        return body.toString();
    }
}
