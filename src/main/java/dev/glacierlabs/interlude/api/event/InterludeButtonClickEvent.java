package dev.glacierlabs.interlude.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

import java.util.Map;

/**
 * Called when a click has passed every check (permissions, form, confirmation
 * and cooldown) and before the button's actions run.
 *
 * <p>A button without actions closes the menu and does nothing else, so a
 * plugin can handle it here. Buttons with a {@code link} are opened by the
 * player's game and never reach the server.</p>
 *
 * <p>Runs on the player's region thread on Folia and on the main thread on Paper.</p>
 *
 * @since 1.0.0
 */
public final class InterludeButtonClickEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final String menuId;
    private final String buttonId;
    private final Map<String, String> answers;
    private boolean cancelled;

    /**
     * Creates the event.
     *
     * @param player player who clicked
     * @param menuId the menu's file name without {@code .yml}
     * @param buttonId id of the button
     * @param answers what the form holds, by field id
     */
    public InterludeButtonClickEvent(Player player, String menuId, String buttonId, Map<String, String> answers) {
        super(player);
        this.menuId = menuId;
        this.buttonId = buttonId;
        this.answers = Map.copyOf(answers);
    }

    /**
     * Returns the menu the button is in.
     *
     * @return the menu's file name without {@code .yml}
     */
    public String getMenuId() {
        return menuId;
    }

    /**
     * Returns the button's id.
     *
     * @return the id from the menu file, {@code exit} for the bottom button or
     *         {@code players} for a button of the player list
     */
    public String getButtonId() {
        return buttonId;
    }

    /**
     * Returns the form's answers by field id, plus {@code target} with the
     * picked player's name for a button of the player list.
     *
     * <p>Players write these, so treat them as untrusted text. A field that no
     * action of this button uses doesn't stop the click, and is left out if its
     * answer isn't valid.</p>
     *
     * @return an unmodifiable map
     */
    public Map<String, String> getAnswers() {
        return answers;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Keeps the button's actions from running. The menu stays open with what
     * the player filled in, and no cooldown starts.
     *
     * @param cancel {@code true} to stop the click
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
