package dev.glacierlabs.interlude.runtime.menu;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import dev.glacierlabs.interlude.api.event.InterludeButtonClickEvent;
import dev.glacierlabs.interlude.api.event.InterludeMenuOpenEvent;
import dev.glacierlabs.interlude.runtime.config.ConfigFolder;
import dev.glacierlabs.interlude.runtime.config.Language;
import dev.glacierlabs.interlude.runtime.config.Settings;
import dev.glacierlabs.interlude.runtime.menu.Menu.Action;
import dev.glacierlabs.interlude.runtime.menu.Menu.Button;
import dev.glacierlabs.interlude.runtime.text.Text;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MenuService {
    private static final String STAFF = "interlude.staff.messages";
    private static final String PROXY = "BungeeCord";

    private record State(Settings settings, Language language, Map<String, Menu> menus) {
    }

    private record Use(UUID player, String menu, String button) {
    }

    private record Pending(String menu, String target, DialogResponseView response) {
    }

    private final Plugin plugin;
    private final ConfigFolder folder;
    private final Map<Use, Long> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
    private final Outbox outbox;
    private final NamespacedKey seen;
    private volatile State state;

    public MenuService(Plugin plugin, ConfigFolder folder) {
        this.plugin = plugin;
        this.folder = folder;
        this.outbox = new Outbox(plugin);
        this.seen = new NamespacedKey(plugin, "seen");
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, PROXY);
    }

    public synchronized List<String> reload() throws IOException, InvalidConfigurationException {
        Settings settings = Settings.read(folder);
        Language language = Language.read(folder, settings.locale());
        MenuFolder read = MenuFolder.read(folder);
        Map<String, Menu> menus = new TreeMap<>(read.menus());
        if (state != null) {
            state.menus().forEach((id, menu) -> {
                if (read.problems().stream().anyMatch(problem -> problem.startsWith("menus/" + id + ".yml:"))) {
                    menus.putIfAbsent(id, menu);
                }
            });
        }
        state = new State(settings, language, menus);
        return read.problems();
    }

    public Settings settings() {
        return state.settings();
    }

    public Language language() {
        return state.language();
    }

    public Map<String, Menu> menus() {
        return state.menus();
    }

    public boolean openLater(Player player, Menu menu) {
        return player.getScheduler().run(plugin, task -> open(player, menu), null) != null;
    }

    private void open(Player player, Menu menu) {
        if (!new Viewer(player).allowed(menu.permission())) {
            player.closeInventory();
            player.sendMessage(language().get("no-permission"));
            return;
        }
        if (!new InterludeMenuOpenEvent(player, menu.id()).callEvent()) {
            player.closeInventory();
            return;
        }
        show(player, menu, null, Map.of());
        play(player, menu.sound());
    }

    void welcome(Player player) {
        Settings settings = settings();
        Menu menu = menus().get(settings.joinMenu());
        if (menu == null || settings.joinRule() == Settings.JoinRule.OFF) {
            return;
        }
        String version = menu.id() + ":" + Integer.toHexString(menu.toString().hashCode());
        String last = player.getPersistentDataContainer().get(seen, PersistentDataType.STRING);
        boolean show = switch (settings.joinRule()) {
            case OFF -> false;
            case FIRST -> !player.hasPlayedBefore() && last == null;
            case CHANGED -> !version.equals(last);
            case ALWAYS -> true;
        };
        if (show) {
            player.getPersistentDataContainer().set(seen, PersistentDataType.STRING, version);
            open(player, menu);
        }
    }

    void forget(Player player) {
        pending.remove(player.getUniqueId());
    }

    private void show(Player player, Menu menu, Component notice, Map<String, String> typed) {
        State now = state;
        player.showDialog(Dialog.create(factory -> Dialogs.fill(factory.empty(), menu,
                new Dialogs.Page(new Viewer(player), notice, typed), now.language(), now.settings().pauseText())));
    }

    void click(Player player, String menuId, String target, DialogResponseView sent) {
        Menu menu = menus().get(menuId);
        if (menu == null) {
            player.closeInventory();
            return;
        }
        Viewer viewer = new Viewer(player);
        Pending waiting = pending.remove(player.getUniqueId());
        if (!viewer.allowed(menu.permission())) {
            open(player, menu);
            return;
        }
        if (target.isEmpty()) {
            boolean known = waiting != null && waiting.menu().equals(menuId);
            show(player, menu, null, known ? typed(menu, waiting.response()) : Map.of());
            return;
        }
        DialogResponseView response = sent;
        String wanted = target;
        boolean confirmed = target.endsWith("/" + Dialogs.CONFIRMED);
        if (confirmed) {
            wanted = target.substring(0, target.length() - Dialogs.CONFIRMED.length() - 1);
            if (waiting == null || !waiting.menu().equals(menuId) || !waiting.target().equals(wanted)) {
                open(player, menu);
                return;
            }
            response = waiting.response();
        }
        String[] parts = wanted.split("/", 2);
        Button button = menu.button(parts[0]);
        if (button == null) {
            show(player, menu, language().get("changed"), Map.of());
            return;
        }
        if (!viewer.allowed(button.permission())) {
            show(player, menu, language().get("no-permission"), Map.of());
            return;
        }

        Map<String, String> typed = typed(menu, response);
        Map<String, String> answers = new HashMap<>();
        Component problem = null;
        for (Field field : menu.fields().values()) {
            Field.Answer answer = field.read(response);
            if (answer.problem() == null) {
                answers.put(field.id(), answer.value());
            } else if (button.uses(field) && problem == null) {
                problem = Text.fill(language().get(answer.problem()), Map.of("field", Text.plain(field.label())));
            }
        }
        if (button.id().equals(Menu.PLAYERS)) {
            Player picked = parts.length == 2 ? online(parts[1]) : null;
            if (picked == null || !viewer.canPick(picked)) {
                show(player, menu, language().get("player-left"), typed);
                return;
            }
            answers.put(Menu.TARGET, picked.getName());
        }
        if (problem == null && !button.confirm().isEmpty() && !confirmed) {
            pending.put(player.getUniqueId(), new Pending(menuId, wanted, response));
            Component question = Text.fill(viewer.text(button.confirm()), answers);
            player.showDialog(Dialog.create(factory -> Dialogs.confirm(factory.empty(), menu, button, question, language())));
            return;
        }
        Use use = new Use(player.getUniqueId(), menuId, button.id());
        if (problem == null) {
            long wait = startCooldown(use, button.cooldown());
            problem = wait == 0 ? null : language().get("cooldown", "{seconds}", Long.toString(wait));
        }
        if (problem != null) {
            show(player, menu, problem, typed);
            return;
        }
        if (!new InterludeButtonClickEvent(player, menuId, button.id(), answers).callEvent()) {
            cooldowns.remove(use);
            show(player, menu, null, typed);
            return;
        }
        if (!button.opensMenu()) {
            player.closeInventory();
        }
        button.actions().forEach(action -> run(player, action, answers));
    }

    private static Map<String, String> typed(Menu menu, DialogResponseView response) {
        Map<String, String> typed = new HashMap<>();
        for (Field field : menu.fields().values()) {
            if (!"form.invalid".equals(field.read(response).problem())) {
                typed.put(field.id(), field.typed(response));
            }
        }
        return typed;
    }

    private static Player online(String id) {
        try {
            return Bukkit.getPlayer(UUID.fromString(id));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private void run(Player player, Action action, Map<String, String> answers) {
        String template = Text.resolve(player, action.value());
        switch (action.type()) {
            case PLAYER -> player.chat("/" + Text.fill(template, answers));
            case CONSOLE -> {
                String command = Text.fill(template, answers);
                Bukkit.getGlobalRegionScheduler().execute(plugin,
                        () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
            }
            case MESSAGE -> player.sendMessage(Text.fill(Text.color(template), answers));
            case BROADCAST -> Bukkit.broadcast(Text.fill(Text.color(template), answers));
            case STAFF -> {
                Component line = Text.fill(Text.color(template), answers);
                Bukkit.getConsoleSender().sendMessage(line);
                Bukkit.getOnlinePlayers().stream().filter(staff -> staff.hasPermission(STAFF))
                        .forEach(staff -> staff.sendMessage(line));
            }
            case DISCORD -> outbox.send(settings().webhook(), Text.plain(Text.fill(Text.color(template), answers)));
            case SOUND -> play(player, action.value());
            case SERVER -> {
                ByteArrayDataOutput message = ByteStreams.newDataOutput();
                message.writeUTF("Connect");
                message.writeUTF(Text.fill(template, answers));
                player.sendPluginMessage(plugin, PROXY, message.toByteArray());
            }
            case MENU -> {
                Menu next = menus().get(action.value());
                if (next == null) {
                    player.closeInventory();
                } else {
                    open(player, next);
                }
            }
        }
    }

    private static void play(Player player, String sound) {
        if (!sound.isEmpty()) {
            player.playSound(Sound.sound(Key.key(sound), Sound.Source.MASTER, 1F, 1F));
        }
    }

    private long startCooldown(Use use, int seconds) {
        if (seconds == 0) {
            return 0;
        }
        long now = System.currentTimeMillis();
        cooldowns.values().removeIf(end -> end <= now);
        Long end = cooldowns.putIfAbsent(use, now + seconds * 1000L);
        return end == null ? 0 : Math.max(1, (end - now + 999) / 1000);
    }
}
