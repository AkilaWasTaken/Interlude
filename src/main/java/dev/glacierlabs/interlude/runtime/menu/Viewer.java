package dev.glacierlabs.interlude.runtime.menu;

import dev.glacierlabs.interlude.runtime.text.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;

public record Viewer(Player player) {
    public static final Viewer EVERYONE = new Viewer(null);

    public boolean allowed(String permission) {
        return permission.isEmpty() || player != null && player.hasPermission(permission);
    }

    boolean canUse(Menu.Button button) {
        return allowed(button.permission()) || player == null && !button.locked().isEmpty();
    }

    public boolean canRead(String text) {
        return player != null || !Text.isPersonal(text);
    }

    public Component text(String text) {
        return Text.color(Text.resolve(player, text));
    }

    public List<Player> others() {
        return player == null ? List.of() : Bukkit.getOnlinePlayers().stream()
                .filter(this::canPick).map(Player.class::cast)
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    boolean canPick(Player other) {
        return !other.getUniqueId().equals(player.getUniqueId()) && player.canSee(other);
    }
}
