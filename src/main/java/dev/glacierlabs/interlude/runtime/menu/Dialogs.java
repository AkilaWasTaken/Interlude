package dev.glacierlabs.interlude.runtime.menu;

import dev.glacierlabs.interlude.runtime.config.Language;
import dev.glacierlabs.interlude.runtime.menu.Menu.Button;
import dev.glacierlabs.interlude.runtime.text.Text;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.ObjectContents;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@SuppressWarnings("UnstableApiUsage")
public final class Dialogs {
    public static final String NAMESPACE = "interlude";
    public static final String CONFIRMED = "yes";
    private static final String HEAD = "head";
    private static final int LINE_HEIGHT = 9;

    private Dialogs() {
    }

    public record Page(Viewer viewer, Component notice, Map<String, String> typed) {
        public static Page of(Viewer viewer) {
            return new Page(viewer, null, Map.of());
        }
    }

    public static void fill(DialogRegistryEntry.Builder entry, Menu menu, Page page, Language language, String outsideText) {
        Viewer viewer = page.viewer();
        List<ActionButton> buttons = new ArrayList<>();
        for (Button button : menu.buttons().values()) {
            if (viewer.canUse(button)) {
                buttons.add(button(menu, button, viewer, language));
            } else if (!button.locked().isEmpty()) {
                buttons.add(ActionButton.builder(viewer.text(button.locked()))
                        .tooltip(button.hover().isEmpty() ? null : viewer.text(button.hover()))
                        .width(width(menu, button)).action(click(menu, button.id())).build());
            }
        }
        if (menu.players() != null) {
            for (Player target : viewer.others()) {
                buttons.add(player(menu, target, viewer));
            }
        }
        ActionButton exit = button(menu, menu.exit(), viewer, language);
        entry.base(base(viewer.text(menu.title()), body(menu, page), menu.escape())
                        .externalTitle(Text.color(outsideText))
                        .inputs(menu.fields().values().stream().map(field -> input(menu, field, page)).toList())
                        .build())
                .type(buttons.isEmpty() ? DialogType.notice(exit)
                        : DialogType.multiAction(buttons, exit, menu.columns()));
    }

    static void confirm(DialogRegistryEntry.Builder entry, Menu menu, Button button, Component question, Language language) {
        entry.base(base(Text.color(button.text().isEmpty() ? menu.title() : button.text()),
                        List.of(DialogBody.plainMessage(question, menu.bodyWidth())), true).build())
                .type(DialogType.confirmation(
                        ActionButton.builder(language.get("confirm.accept")).width(menu.buttonWidth())
                                .action(click(menu, button.id() + "/" + CONFIRMED)).build(),
                        ActionButton.builder(language.get("confirm.cancel")).width(menu.buttonWidth())
                                .action(click(menu, "")).build()));
    }

    public static DialogBase.Builder base(Component title, List<? extends DialogBody> body, boolean escape) {
        return DialogBase.builder(title).pause(false).canCloseWithEscape(escape)
                .afterAction(DialogBase.DialogAfterAction.NONE).body(body);
    }

    private static List<DialogBody> body(Menu menu, Page page) {
        List<DialogBody> body = new ArrayList<>();
        if (page.notice() != null) {
            body.add(DialogBody.plainMessage(page.notice(), menu.bodyWidth()));
        }
        for (Menu.Line line : menu.body()) {
            if (!page.viewer().canRead(line.text())) {
                continue;
            }
            Component text = page.viewer().text(line.text());
            Material material = line.item().isEmpty() ? null : Material.matchMaterial(line.item());
            if (material == null || !material.isItem() || material.isAir()) {
                body.add(DialogBody.plainMessage(text, menu.bodyWidth()));
            } else {
                ItemStack item = ItemStack.of(material);
                Player player = page.viewer().player();
                if (player != null) {
                    item.editMeta(SkullMeta.class, meta -> meta.setPlayerProfile(player.getPlayerProfile()));
                }
                body.add(DialogBody.item(item)
                        .description(line.text().isEmpty() ? null : DialogBody.plainMessage(text, menu.bodyWidth()))
                        .showTooltip(false).build());
            }
        }
        return body;
    }

    private static ActionButton button(Menu menu, Button button, Viewer viewer, Language language) {
        Component text = button.text().isEmpty() ? language.get("close") : viewer.text(button.text());
        return ActionButton.builder(icon(button.icon(), viewer.player(), text))
                .tooltip(button.hover().isEmpty() ? null : viewer.text(button.hover()))
                .width(width(menu, button))
                .action(button.link().isEmpty() ? click(menu, button.id())
                        : DialogAction.staticAction(ClickEvent.openUrl(button.link())))
                .build();
    }

    private static ActionButton player(Menu menu, Player target, Viewer viewer) {
        Button button = menu.players();
        Map<String, String> name = Map.of(Menu.TARGET, target.getName());
        Component text = button.text().isEmpty() ? Component.text(target.getName())
                : Text.fill(viewer.text(button.text()), name);
        return ActionButton.builder(icon(button.icon().isEmpty() ? HEAD : button.icon(), target, text))
                .tooltip(button.hover().isEmpty() ? null : Text.fill(viewer.text(button.hover()), name))
                .width(width(menu, button))
                .action(click(menu, Menu.PLAYERS + "/" + target.getUniqueId()))
                .build();
    }

    private static int width(Menu menu, Button button) {
        return button.width() == 0 ? menu.buttonWidth() : button.width();
    }

    private static DialogAction click(Menu menu, String target) {
        return DialogAction.customClick(Key.key(NAMESPACE, menu.id() + "/" + target), null);
    }

    public static Component icon(String icon, Player head, Component text) {
        if (icon.isEmpty() || icon.equals(HEAD) && head == null) {
            return text;
        }
        Component image;
        if (icon.equals(HEAD)) {
            image = Component.object(ObjectContents.playerHead(head.getPlayerProfile()));
        } else {
            Key sprite = Key.key(icon.contains("/") ? icon : "item/" + icon);
            image = Component.object(ObjectContents.sprite(
                    Key.key(sprite.value().startsWith("block/") ? "blocks" : "items"), sprite));
        }
        return Component.textOfChildren(image.color(NamedTextColor.WHITE), Component.space(), text);
    }

    private static DialogInput input(Menu menu, Field field, Page page) {
        Component label = page.viewer().text(field.label());
        String initial = page.typed().getOrDefault(field.id(), field.initial());
        int width = menu.bodyWidth();
        return switch (field.type()) {
            case TEXT -> text(field.id(), label, initial, field.maxLength(), field.lines(), width);
            case CHOICE -> DialogInput.singleOption(field.id(), label, field.options().entrySet().stream()
                    .map(option -> SingleOptionDialogInput.OptionEntry.create(option.getKey(),
                            page.viewer().text(option.getValue()), option.getKey().equals(initial)))
                    .toList()).width(width).build();
            case SLIDER -> DialogInput.numberRange(field.id(), label, field.min(), field.max())
                    .step(field.step()).initial(Float.valueOf(initial)).width(width).build();
            case TOGGLE -> DialogInput.bool(field.id(), label).initial(Boolean.parseBoolean(initial)).build();
        };
    }

    public static DialogInput text(String id, Component label, String initial, int maxLength, int lines, int width) {
        return DialogInput.text(id, label).width(width).maxLength(maxLength)
                .initial(initial.length() > maxLength ? "" : initial)
                .multiline(lines == 1 ? null : TextDialogInput.MultilineOptions.create(lines, lines * LINE_HEIGHT + 8))
                .build();
    }
}
