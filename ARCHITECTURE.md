# Interlude structure

One Maven project, one plugin jar, no shaded libraries.

```text
dev.glacierlabs.interlude
├── Interlude               Plugin entry point
├── InterludeBootstrap      Puts menus on the pause screen and the quick key
├── api                     For other plugins: InterludeApi, InterludeProvider, events, MenuInfo
└── runtime
    ├── bridge/             The API's implementation
    ├── commands/           /menu and /interlude
    ├── config/             ConfigFolder, Settings, Language
    ├── menu/
    │   ├── Menu, Field     What a menu file says. No server needed
    │   ├── MenuReader      YAML to Menu, or one line about what's wrong
    │   ├── MenuFolder      Every menu, plus the list of problems
    │   ├── Dialogs         Menu to the game's dialog
    │   ├── MenuService     Opens menus and runs buttons
    │   ├── Viewer          Who a menu is drawn for, or EVERYONE
    │   ├── Outbox          Messages to the Discord webhook
    │   └── ClickListener   Clicks from the client, joins and quits
    └── text/               Colours, placeholders and form answers
```

## Two copies of a menu

The pause screen and the quick key can only point at dialogs in the server's registry. That registry is filled before
any plugin is enabled and sent to players while they log in, so `InterludeBootstrap` reads the files on its own and
registers a copy drawn for `Viewer.EVERYONE`. Everything else is drawn for one player when it opens.

Both copies send the same click, `interlude:<menu>/<button>`, and the server looks the button up in the menus it has
now. An old copy on the pause screen can't run an old action.

## Clicks

A click is a packet, and a modified client can send any of them. `MenuService.click` checks the menu's permission, the
button's permission, every answer against its field, the picked player, the confirmation and the cooldown, in that
order.

A confirmation is a second dialog. The form's answers wait on the server in `Pending`, so Yes only runs what that player
was asked about, and No brings the form back as it was.

Placeholders are filled in before answers, and answers in a single pass, so an answer is never read as a placeholder,
a token or a colour code.

Dialogs use the `NONE` after-action: the client leaves the menu up until the server replaces or closes it. With `CLOSE`
the pause screen would flash between two menus. `closeInventory` closes any screen on the client, dialogs included.

`InterludeButtonClickEvent` comes after all of those checks. Cancelling it gives the cooldown back and shows the form
again.

`player:` actions go through `chat()`, the way a typed command does, so combat tags and command blockers still apply.
Text tags are limited to ones that change how text looks, because a placeholder can hold text a player wrote.

The Discord webhook link works like a password, so errors never print it. Messages are sent with an empty
`allowed_mentions`, or a form could ping @everyone.

## Folia

Clicks and openings run on the player's scheduler, console commands on the global one. The API's `openMenu` goes through
the player's scheduler too, so it can be called from any thread.

## Join menu

It opens two seconds after the join, because the client drops a dialog that arrives while it's still loading the world.

The last menu a player saw by joining is kept on the player as a hash of the menu. That is how `changed` knows an edit
from a restart. Changing `Menu` or its records changes the hash, so an update can show the menu once more.
