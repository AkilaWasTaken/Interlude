/**
 * The supported way for other plugins to work with Interlude.
 *
 * <pre>{@code
 * InterludeProvider.getIfPresent()
 *         .ifPresent(interlude -> interlude.openMenu(player, "rules"));
 * }</pre>
 *
 * <p>The API is part of the normal Interlude jar. Use that jar as a
 * {@code provided} dependency. If Interlude is optional for your plugin, check
 * that it's installed before loading a class that uses these types.</p>
 *
 * <p>Only this package and its subpackages are covered by the compatibility
 * policy. Everything else is an implementation detail.</p>
 *
 * @since 1.0.0
 */
package dev.glacierlabs.interlude.api;
