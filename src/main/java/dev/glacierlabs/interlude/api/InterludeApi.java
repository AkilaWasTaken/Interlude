package dev.glacierlabs.interlude.api;

import dev.glacierlabs.interlude.api.model.MenuInfo;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

/**
 * Public entry point for Interlude integrations.
 *
 * <p>Get it from {@link InterludeProvider}. Every method can be called from any
 * thread, on Paper and on Folia. The service stays valid until Interlude is
 * disabled, also across {@code /interlude reload}.</p>
 *
 * @since 1.0.0
 */
public interface InterludeApi {

    /**
     * API contract version of this artifact. It is independent of the
     * Interlude plugin version.
     */
    String API_VERSION = "1.0.0";

    /**
     * Returns the API contract version of the running plugin.
     *
     * @return the API version, such as {@code 1.0.0}
     */
    String getApiVersion();

    /**
     * Returns the installed Interlude version.
     *
     * @return the plugin version
     */
    String getPluginVersion();

    /**
     * Lists the loaded menus by name.
     *
     * @return an unmodifiable snapshot, which a reload doesn't change
     */
    List<MenuInfo> getMenus();

    /**
     * Looks up one menu.
     *
     * @param menuId the menu's file name without {@code .yml}
     * @return the menu, or an empty optional if none with that name is loaded
     * @throws NullPointerException if {@code menuId} is {@code null}
     */
    Optional<MenuInfo> getMenu(String menuId);

    /**
     * Opens a menu for a player on their next tick, the way {@code /menu} does.
     * A player without the menu's permission is told so instead.
     *
     * @param player player to open it for
     * @param menuId the menu's file name without {@code .yml}
     * @return {@code false} if there is no such menu or the player has left
     * @throws NullPointerException if an argument is {@code null}
     */
    boolean openMenu(Player player, String menuId);
}
