package dev.glacierlabs.interlude.runtime.bridge;

import dev.glacierlabs.interlude.api.InterludeApi;
import dev.glacierlabs.interlude.api.model.MenuInfo;
import dev.glacierlabs.interlude.runtime.menu.Menu;
import dev.glacierlabs.interlude.runtime.menu.MenuService;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@SuppressWarnings("UnstableApiUsage")
public record InterludeApiService(JavaPlugin plugin, MenuService menus) implements InterludeApi {
    @Override
    public String getApiVersion() {
        return API_VERSION;
    }

    @Override
    public String getPluginVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public List<MenuInfo> getMenus() {
        return menus.menus().values().stream().map(InterludeApiService::info).toList();
    }

    @Override
    public Optional<MenuInfo> getMenu(String menuId) {
        return Optional.ofNullable(menus.menus().get(Objects.requireNonNull(menuId, "menuId"))).map(InterludeApiService::info);
    }

    @Override
    public boolean openMenu(Player player, String menuId) {
        Objects.requireNonNull(player, "player");
        Menu menu = menus.menus().get(Objects.requireNonNull(menuId, "menuId"));
        return menu != null && menus.openLater(player, menu);
    }

    static MenuInfo info(Menu menu) {
        return new MenuInfo(menu.id(), menu.permission(), List.copyOf(menu.buttons().keySet()), List.copyOf(menu.fields().keySet()));
    }
}
