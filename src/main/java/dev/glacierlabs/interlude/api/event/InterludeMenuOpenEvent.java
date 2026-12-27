package dev.glacierlabs.interlude.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * Called before the server opens a menu for a player: by command, on join,
 * from another menu or through the API.
 *
 * <p>The pause screen and the Quick Actions key open their menu inside the
 * player's game, without asking the server, so there is no event for those
 * two. Clicks in them do call {@link InterludeButtonClickEvent}.</p>
 *
 * <p>Runs on the player's region thread on Folia and on the main thread on Paper.</p>
 *
 * @since 1.0.0
 */
public final class InterludeMenuOpenEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final String menuId;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param player player the menu opens for
     * @param menuId the menu's file name without {@code .yml}
     */
    public InterludeMenuOpenEvent(Player player, String menuId) {
        super(player);
        this.menuId = menuId;
    }

    /**
     * Returns the menu that is about to open.
     *
     * @return the menu's file name without {@code .yml}
     */
    public String getMenuId() {
        return menuId;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Keeps the menu from opening. The menu the player came from closes too.
     *
     * @param cancel {@code true} to keep it closed
     */
    @Override
    public void setCancelled(boolean cancel) {
        cancelled = cancel;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * Returns this event type's handler list.
     *
     * @return the handler list
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
