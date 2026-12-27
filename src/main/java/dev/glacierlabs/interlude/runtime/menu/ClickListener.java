package dev.glacierlabs.interlude.runtime.menu;

import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

@SuppressWarnings("UnstableApiUsage")
public final class ClickListener implements Listener {
    private static final long JOIN_DELAY = 40;
    private final Plugin plugin;
    private final MenuService menus;

    public ClickListener(Plugin plugin, MenuService menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @EventHandler
    public void onClick(PlayerCustomClickEvent event) {
        if (!event.getIdentifier().namespace().equals(Dialogs.NAMESPACE)
                || !(event.getCommonConnection() instanceof PlayerGameConnection connection)) {
            return;
        }
        String[] target = event.getIdentifier().value().split("/", 2);
        if (target.length == 2) {
            Player player = connection.getPlayer();
            var response = event.getDialogResponseView();
            player.getScheduler().run(plugin, task -> menus.click(player, target[0], target[1], response), null);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().getScheduler().runDelayed(plugin, task -> menus.welcome(event.getPlayer()), null, JOIN_DELAY);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        menus.forget(event.getPlayer());
    }
}
