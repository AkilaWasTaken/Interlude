package dev.glacierlabs.interlude;

import dev.glacierlabs.interlude.api.InterludeApi;
import dev.glacierlabs.interlude.runtime.bridge.InterludeApiService;
import dev.glacierlabs.interlude.runtime.commands.InterludeCommands;
import dev.glacierlabs.interlude.runtime.config.ConfigFolder;
import dev.glacierlabs.interlude.runtime.menu.ClickListener;
import dev.glacierlabs.interlude.runtime.menu.MenuService;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public final class Interlude extends JavaPlugin {
    @Override
    public void onEnable() {
        MenuService menus = new MenuService(this, new ConfigFolder(getDataPath()));
        try {
            menus.reload().forEach(getLogger()::warning);
        } catch (Exception exception) {
            getLogger().log(Level.SEVERE, "Interlude couldn't read its files", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(new ClickListener(this, menus), this);
        new InterludeCommands(this, menus).register();
        getServer().getServicesManager().register(InterludeApi.class, new InterludeApiService(this, menus), this, ServicePriority.Normal);
    }
}
