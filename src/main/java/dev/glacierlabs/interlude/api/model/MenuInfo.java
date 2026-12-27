package dev.glacierlabs.interlude.api.model;

import java.util.List;

/**
 * A loaded menu.
 *
 * @param id the menu's file name without {@code .yml}
 * @param permission permission needed to open it, empty if there is none
 * @param buttons ids of its buttons, in order
 * @param fields ids of its form fields, in order
 * @since 1.0.0
 */
public record MenuInfo(String id, String permission, List<String> buttons, List<String> fields) {

    /**
     * Creates the snapshot.
     *
     * @throws NullPointerException if a list or one of its entries is {@code null}
     */
    public MenuInfo {
        buttons = List.copyOf(buttons);
        fields = List.copyOf(fields);
    }
}
