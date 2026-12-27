package dev.glacierlabs.interlude.runtime.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.glacierlabs.interlude.runtime.menu.Menu;
import dev.glacierlabs.interlude.runtime.menu.MenuService;
import dev.glacierlabs.interlude.runtime.menu.Viewer;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.logging.Level;

@SuppressWarnings("UnstableApiUsage")
public final class InterludeCommands {
    private static final String USE = "interlude.members.menu";
    private static final String OPEN = "interlude.manage.open";
    private static final String LIST = "interlude.manage.list";
    private static final String RELOAD = "interlude.manage.reload";

    private final JavaPlugin plugin;
    private final MenuService menus;

    public InterludeCommands(JavaPlugin plugin, MenuService menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    public void register() {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var settings = menus.settings();
            event.registrar().register(Commands.literal(settings.command())
                    .requires(source -> source.getSender().hasPermission(USE))
                    .executes(context -> openOwn(context, settings.commandMenu()))
                    .then(menuArgument(false).executes(context -> openOwn(context, menuId(context))))
                    .build(), "Open the server menu", settings.aliases());
            event.registrar().register(Commands.literal("interlude")
                    .requires(source -> List.of(OPEN, LIST, RELOAD).stream().anyMatch(source.getSender()::hasPermission))
                    .executes(this::help)
                    .then(sub("help", null).executes(this::help))
                    .then(sub("list", LIST).executes(this::list))
                    .then(sub("reload", RELOAD).executes(this::reload))
                    .then(sub("open", OPEN).then(menuArgument(true)
                            .executes(context -> openOwn(context, menuId(context)))
                            .then(Commands.argument("player", ArgumentTypes.player()).executes(this::openOther))))
                    .build(), "Manage Interlude and its menus");
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> sub(String name, String permission) {
        return Commands.literal(name).requires(source -> permission == null || source.getSender().hasPermission(permission));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> menuArgument(boolean all) {
        return Commands.argument("menu", StringArgumentType.word()).suggests((context, builder) -> {
            CommandSender sender = context.getSource().getSender();
            menus.menus().values().stream()
                    .filter(menu -> menu.id().startsWith(builder.getRemainingLowerCase()))
                    .filter(menu -> all || sender instanceof Player player && new Viewer(player).allowed(menu.permission()))
                    .forEach(menu -> builder.suggest(menu.id()));
            return builder.buildFuture();
        });
    }

    private static String menuId(CommandContext<CommandSourceStack> context) {
        return StringArgumentType.getString(context, "menu");
    }

    private int openOwn(CommandContext<CommandSourceStack> context, String id) {
        if (context.getSource().getExecutor() instanceof Player player) {
            return open(context.getSource().getSender(), player, id);
        }
        return say(context, "must-be-player");
    }

    private int openOther(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Player player = context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource()).getFirst();
        if (open(context.getSource().getSender(), player, menuId(context)) == 0) {
            return 0;
        }
        return say(context, "opened", "{menu}", menuId(context), "{player}", player.getName());
    }

    private int open(CommandSender sender, Player player, String id) {
        Menu menu = menus.menus().get(id);
        if (menu == null) {
            sender.sendMessage(menus.language().get("unknown-menu", "{menu}", id));
            return 0;
        }
        menus.openLater(player, menu);
        return Command.SINGLE_SUCCESS;
    }

    private int help(CommandContext<CommandSourceStack> context) {
        String command = menus.settings().command();
        for (String key : List.of("header", "menu", "open", "list", "reload")) {
            say(context, "help." + key, "{command}", command);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int list(CommandContext<CommandSourceStack> context) {
        say(context, "list.header", "{count}", Integer.toString(menus.menus().size()));
        for (Menu menu : menus.menus().values()) {
            say(context, "list.menu", "{menu}", menu.id(), "{buttons}", Integer.toString(menu.buttons().size()),
                    "{fields}", Integer.toString(menu.fields().size()));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandContext<CommandSourceStack> context) {
        try {
            List<String> problems = menus.reload();
            say(context, "reload.done", "{count}", Integer.toString(menus.menus().size()));
            problems.forEach(problem -> say(context, "reload.problem", "{problem}", problem));
            say(context, "reload.restart");
            return Command.SINGLE_SUCCESS;
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Reload failed, the old menus stay", exception);
            say(context, "reload.failed");
            return 0;
        }
    }

    private int say(CommandContext<CommandSourceStack> context, String key, String... values) {
        context.getSource().getSender().sendMessage(menus.language().get(key, values));
        return Command.SINGLE_SUCCESS;
    }
}
