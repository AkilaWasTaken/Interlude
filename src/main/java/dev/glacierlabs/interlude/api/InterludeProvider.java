package dev.glacierlabs.interlude.api;

import org.bukkit.Bukkit;

import java.util.Optional;

/**
 * Finds the running {@link InterludeApi} in Bukkit's service registry.
 *
 * <p>Compile against the Interlude jar as a provided dependency and do not
 * shade these classes.</p>
 *
 * @since 1.0.0
 */
public final class InterludeProvider {

    private InterludeProvider() {
    }

    /**
     * Looks up the API without throwing.
     *
     * @return the API, or an empty optional while Interlude isn't running
     */
    public static Optional<InterludeApi> getIfPresent() {
        return Optional.ofNullable(Bukkit.getServicesManager().load(InterludeApi.class));
    }

    /**
     * Returns the API.
     *
     * @return the API
     * @throws IllegalStateException if Interlude isn't running
     */
    public static InterludeApi get() {
        return getIfPresent().orElseThrow(() -> new IllegalStateException(
                "Interlude's API is not registered. Check the dependency and do not shade its API classes."));
    }
}
