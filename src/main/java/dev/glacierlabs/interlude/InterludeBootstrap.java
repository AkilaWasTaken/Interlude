package dev.glacierlabs.interlude;

import dev.glacierlabs.interlude.runtime.config.ConfigFolder;
import dev.glacierlabs.interlude.runtime.config.Language;
import dev.glacierlabs.interlude.runtime.config.Settings;
import dev.glacierlabs.interlude.runtime.menu.Dialogs;
import dev.glacierlabs.interlude.runtime.menu.Menu;
import dev.glacierlabs.interlude.runtime.menu.MenuFolder;
import dev.glacierlabs.interlude.runtime.menu.Viewer;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.tags.DialogTagKeys;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@SuppressWarnings("UnstableApiUsage")
public final class InterludeBootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext context) {
        Settings settings;
        Language language;
        Map<String, Menu> menus;
        try {
            ConfigFolder folder = new ConfigFolder(context.getDataDirectory());
            settings = Settings.read(folder);
            language = Language.read(folder, settings.locale());
            menus = MenuFolder.read(folder).menus();
        } catch (Exception exception) {
            context.getLogger().error("The pause button is off until the next restart: Interlude couldn't read its files", exception);
            return;
        }

        Map<TagKey<Dialog>, Menu> places = new LinkedHashMap<>();
        place(context, places, DialogTagKeys.PAUSE_SCREEN_ADDITIONS, "pause-button", settings.pauseButton(), menus);
        place(context, places, DialogTagKeys.QUICK_ACTIONS, "quick-key", settings.quickKey(), menus);

        List<Menu> registered = new ArrayList<>();
        context.getLifecycleManager().registerEventHandler(RegistryEvents.DIALOG.compose().newHandler(event -> {
            for (Menu menu : new LinkedHashSet<>(places.values())) {
                try {
                    event.registry().register(key(menu), entry -> Dialogs.fill(entry, menu,
                            Dialogs.Page.of(Viewer.EVERYONE), language, settings.pauseText()));
                    registered.add(menu);
                } catch (RuntimeException exception) {
                    context.getLogger().error("Menu {} can't be put on the pause screen", menu.id(), exception);
                }
            }
        }));
        places.forEach((tag, menu) -> context.getLifecycleManager().registerEventHandler(
                LifecycleEvents.TAGS.postFlatten(RegistryKey.DIALOG).newHandler(event -> {
                    if (registered.contains(menu)) {
                        event.registrar().addToTag(tag, List.of(key(menu)));
                    }
                })));
    }

    private static void place(BootstrapContext context, Map<TagKey<Dialog>, Menu> places, TagKey<Dialog> tag,
                              String setting, String id, Map<String, Menu> menus) {
        if (id.isEmpty()) {
            return;
        }
        Menu menu = menus.get(id);
        if (menu == null) {
            context.getLogger().warn("settings.yml: {} points to menu {}, which doesn't exist", setting, id);
        } else if (!menu.permission().isEmpty()) {
            context.getLogger().warn("settings.yml: {} points to menu {}, which needs a permission. "
                    + "Everyone gets the same pause screen, so use an open menu here", setting, id);
        } else {
            List<String> left = menu.personalParts();
            boolean first = !places.containsValue(menu);
            places.put(tag, menu);
            if (first && !left.isEmpty()) {
                context.getLogger().info("Menu {}: {} only show with the command, not on the pause screen", id, String.join(", ", left));
            }
        }
    }

    private static TypedKey<Dialog> key(Menu menu) {
        return TypedKey.create(RegistryKey.DIALOG, Key.key("interlude", menu.id()));
    }
}
