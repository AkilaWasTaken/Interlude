<div align="center">
    <img src="./.github/thumbnail.png" alt="Interlude, your own menus on the pause screen for Paper and Folia" width="880" />
    <br /><br />
    <p>Your own menus on Minecraft's pause screen, from <a href="https://glacierlabs.dev">GlacierLabs</a>.</p>
    <p>
        <a href="https://builtbybit.com/resources/interlude-custom-own-screen.149757/"><strong>Download free on BuiltByBit</strong></a>
        ·
        <a href="https://www.spigotmc.org/resources/put-your-own-menu-on-the-pause-screen-interlude-for-minecraft-servers-paper-folia.142093/"><strong>SpigotMC</strong></a>
        ·
        <a href="https://glacierlabs.dev/docs/interlude/introduction"><strong>Documentation</strong></a>
        ·
        <a href="https://glacierlabs.dev"><strong>glacierlabs.dev</strong></a>
        ·
        <a href="https://discord.glacierlabs.dev"><strong>Join our Discord</strong></a>
    </p>
    <p>
        <img src="https://img.shields.io/badge/Version-1.0.0-A0B4C8?style=flat-square" alt="Version" />
        <img src="https://img.shields.io/badge/Java-21+-647F9C?style=flat-square&logo=openjdk&logoColor=white" alt="Java" />
        <img src="https://img.shields.io/badge/Paper-25374D?style=flat-square" alt="Paper" />
        <img src="https://img.shields.io/badge/Folia-647F9C?style=flat-square" alt="Folia" />
    </p>
</div>

# Interlude

Interlude puts your own menus on Minecraft's pause screen. Players press Esc, click your button and find the rules,
your links, a way to reach staff, or anything else you set up. There's no mod and no resource pack: the menus are the
game's own dialogs.

## Features

- Your button on the pause screen, plus the Quick Actions key (G) and `/menu`
- One text file per menu, with seven menus to start from
- Forms with text boxes, lists, sliders and switches, sent to staff chat, Discord or a command
- A menu that opens when somebody joins: on their first visit, once after every edit, or every time
- One button repeated for every player online, with their face
- Buttons locked by permission, with a cooldown, or with a question to confirm first
- Website links, item icons, hex colours, gradients and sounds
- PlaceholderAPI in text and actions
- A mistake in a file is explained on reload, and the menu's last good version stays up
- An API and events for other plugins

## Requirements

- Paper 1.21.11 or newer, or Folia
- Java 21 or newer, whichever your server version needs
- Optional: [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) for placeholders

## Installation

1. Download `Interlude-1.0.0.jar` from [BuiltByBit](https://builtbybit.com/resources/interlude-custom-own-screen.149757/), [SpigotMC](https://www.spigotmc.org/resources/put-your-own-menu-on-the-pause-screen-interlude-for-minecraft-servers-paper-folia.142093/) or [GitHub](https://github.com/AkilaWasTaken/Interlude/releases/latest), put it in `plugins/` and start the server.
2. Join and press Esc. The button is there. The Quick Actions key (G) and `/menu` open the same menu.
3. Edit the files in `plugins/Interlude/menus/` and run `/interlude reload`.

The menus that come with it are examples. The Spawn button runs `/spawn`, so remove it from `menus/home.yml` if your
server doesn't have that command, and put your own links in `menus/links.yml`.

## Commands

| Command | Aliases | Description |
| --- | --- | --- |
| `/menu [name]` | `servermenu` | Opens the server menu, or the one you name |
| `/interlude help` | | Lists the commands |
| `/interlude open <menu> [player]` | | Opens a menu for you or someone else |
| `/interlude list` | | Every loaded menu, with its buttons and fields |
| `/interlude reload` | | Reads the files again and names anything that's wrong in them |

The name of `/menu` and its aliases are set in `settings.yml`.

## Permissions

| Permission | Default | Allows |
| --- | --- | --- |
| `interlude.members.menu` | everyone | `/menu` |
| `interlude.manage.open` | op | `/interlude open` |
| `interlude.manage.list` | op | `/interlude list` |
| `interlude.manage.reload` | op | `/interlude reload` |
| `interlude.staff.messages` | op | Receiving what buttons send with `staff:` |
| `interlude.admin` | op | All of the above |

Menus and buttons can ask for any other permission you like.

## Configuration

| File | Contents |
| --- | --- |
| `settings.yml` | Language, the pause button, the quick key, the command, the join menu and the Discord webhook |
| `menus/<name>.yml` | One menu each |
| `lang/en/global.yml` | Every message. Copy the folder to translate it, and set `locale`. Missing lines stay English |

The files explain their options in comments.

## Menus

Every file in `menus/` is a menu, and its file name is the menu's name. This is a whole one:

```yaml
title: "&#A0B4C8&l✦ Travel"
columns: 2

body:
  - "Where to?"
  - item: compass
    text: "Warps are free"

buttons:
  spawn:
    text: "Spawn"
    hover: "Back to the start"
    icon: item/ender_pearl
    actions:
      - "player: spawn"
  vip:
    text: "VIP island"
    permission: myserver.vip
    cooldown: 30
    actions:
      - "console: warp vip {player}"
      - "message: Have fun, {player}!"

exit:
  text: "Back"
  actions:
    - "menu: home"
```

| Menu setting | What it does |
| --- | --- |
| `title` | The heading |
| `permission` | Only players with it can open the menu |
| `sound` | Played when the menu opens, such as `item.book.page_turn` |
| `escape` | `false` means Esc does nothing, only a button closes the menu |
| `columns`, `button-width`, `body-width` | The layout. 2, 150 and 300 if you leave them out |
| `body` | Lines of text, each with an item next to it if you like |
| `fields` | Makes the menu a form, see below |
| `buttons` | The buttons, in order |
| `players` | One button, repeated for everyone else online. See below |
| `exit` | The button at the bottom, which Esc also presses. Closes the menu unless it has actions |

| Button setting | What it does |
| --- | --- |
| `text`, `hover` | What it says, and what it says when you point at it |
| `icon` | An item or block texture, such as `item/book` or `block/ice`, or `head` for the player's face |
| `width` | Its own width, when it should differ from `button-width` |
| `permission` | Hides the button from everyone else |
| `locked` | Text to show everyone else instead of hiding the button |
| `confirm` | A question the player answers with yes or no first |
| `cooldown` | Seconds before the same player can use it again |
| `link` | A website. The game asks the player before opening it. Can't be combined with `actions` |
| `actions` | What happens, from top to bottom |

| Action | What it does |
| --- | --- |
| `player: <command>` | The player runs a command, with their own permissions |
| `console: <command>` | The console runs a command |
| `message: <text>` | The player gets a chat message |
| `broadcast: <text>` | Everyone gets a chat message |
| `staff: <text>` | Everyone with `interlude.staff.messages` gets it, and so does the console |
| `discord: <text>` | Goes to the webhook in `settings.yml`. It can't ping anyone |
| `sound: <name>` | The player hears a sound |
| `server: <name>` | Sends the player to another server on your BungeeCord or Velocity proxy |
| `menu: <name>` | Opens another menu. Has to be the last action |

`{player}`, `{online}` and PlaceholderAPI placeholders work in text and actions. Text also takes
`<gradient:#A0B4C8:#E2E8F0>`, `<head:{player}>` for a face, `<key:key.quickActions>` for whatever key the player uses,
and `<sprite:items:item/book>` for a texture. Tags that click or run something are left as plain text.

## A button for every player

`players` works like a button, with `{target}` for the player on it. `menus/players.yml` is a working example.

```yaml
players:
  text: "{target}"
  icon: head
  actions:
    - "player: tpa {target}"
```

Players your vanish plugin hides from the viewer aren't listed. The list has no pages, so it gets long with hundreds of
players online.

## When somebody joins

`join` in `settings.yml` opens a menu by itself: `first` on a player's first visit, `changed` once per player and again
after you edit the menu, `always` on every join, or `off`. New servers start with `first` and the welcome menu.

## Forms

Give a menu `fields`, and use each field's `{name}` in an action. `menus/contact.yml` is a working example.

| Type | Settings |
| --- | --- |
| `text` | `max-length`, `lines`, `required`, `one-word` |
| `choice` | `options`. The name on the left goes into the action |
| `slider` | `min`, `max`, `step` |
| `toggle` | `checked` and `unchecked`, the words that go into the action |

All of them take a `label` and an `initial` value. If something is missing, the form opens again with a note and
keeps what the player wrote.

Set `one-word: true` on every text field that goes into a command as a name. It refuses spaces and `@`, so
nobody can add arguments or select every player. Other text goes into the command as typed, so put it at the end.

## The pause screen

The game learns about the pause button and the quick key when the server starts, and everyone gets the same copy:

- Changes to the menu they open show up there after a restart. Everywhere else `/interlude reload` is enough.
- Lines with placeholders, buttons with a permission and the player list are left out of that copy. `/menu` shows them.
  Put them in a submenu, and they work from the pause screen too.
- A button with `locked` looks open there, because the copy doesn't know who is looking. The click is still checked.
- The yellow sign next to the title is Minecraft's own. It can't be removed.

If a datapack or another plugin adds its own pause button, the game gathers them behind one "Custom Options" button.

## Developer API

Compile against the plugin jar with `provided` scope, add Interlude to your plugin's dependencies, and ask the provider
for the API:

```java
InterludeProvider.getIfPresent()
        .ifPresent(interlude -> interlude.openMenu(player, "rules"));
```

`getMenus()` and `getMenu(name)` say which menus are loaded and what's in them. Everything can be called from any thread.

| Event | When |
| --- | --- |
| `InterludeMenuOpenEvent` | Before the server opens a menu. Cancel it to keep the menu closed |
| `InterludeButtonClickEvent` | After a click passed every check, before its actions run. Has the form's answers. Cancel it to stop the actions |

A button without actions still calls `InterludeButtonClickEvent`, so your plugin can do the work. Two things happen
inside the player's game and call no event: the pause screen or the quick key opening its menu, and a `link`.

`mvn javadoc:javadoc` writes the API docs to `target/site/apidocs/`.

## Building

You need Java 21 and Maven:

```bash
mvn clean verify
```

The jar lands in `target/Interlude-1.0.0.jar`.

## Contributing

Bug reports and pull requests are welcome. For a bug, say which server version you run, what you did and what the
console printed. For a pull request, run `mvn clean verify` first and add a test for any rule you change.
[ARCHITECTURE.md](ARCHITECTURE.md) explains how the plugin is put together.

## Licence

Interlude is under the [MIT licence](LICENSE).
