# Commands

All RPG Lore commands start with `/rpglore`. Operator commands require **permission level 2** (cheats enabled in singleplayer); `/rpglore collection` is available to **every player**.

> [!NOTE]
> **Platform scope:** This page documents the full **Forge `1.20.1` (`v2.2.2`)** command set. The legacy **NeoForge `1.21.1` (`1.0.0`)** CurseForge build only includes the initial `/rpglore reload`, `/rpglore give`, and `/rpglore list` commands (without `validate`, `collection`, `[track]`, or `codex` subcommands).

## Command reference

![RPG Lore screenshot showing commands list chat in Minecraft](/screenshots/docs/rpg-lore/rpglore-commands-list-chat.webp "Review loaded book IDs, categories, and available /rpglore commands directly in chat.")

| Command | Permission | Description |
|---|---|---|
| `/rpglore reload` | Level 2 (OP) | Rescans `config/rpg_lore/books/` and merges it onto the active datapack layer, prunes stale tracking data, and resyncs affected online players |
| `/rpglore validate` | Level 2 (OP) | Reports captured diagnostics for every parsed source across both datapack and config layers without triggering a reload |
| `/rpglore validate <book_id>` | Level 2 (OP) | Prints full captured diagnostics for a single book definition to chat and `latest.log` |
| `/rpglore give <targets> <book_id> [track]` | Level 2 (OP) | Gives a physical Lore Book item to target player(s). Set `track` to `true` to count toward `max_copies_per_player` (defaults to `false`) |
| `/rpglore list` | Level 2 (OP) | Lists every currently loaded book ID, title, and category |
| `/rpglore collection` | Level 0 (All) | Displays your own Codex progress (`collected / total`) and collected book titles (players only) |
| `/rpglore codex give <targets>` | Level 2 (OP) | Gives a Lore Codex item with a pre-synced tooltip cache to target player(s) |
| `/rpglore codex status <target>` | Level 2 (OP) | Shows a single player's Codex progress, duplicate mode, and collected book IDs |
| `/rpglore codex add <targets> <book_id>` | Level 2 (OP) | Adds a book directly to target players' Codex collections (respects `codex.enabled` and `codex_exclude`, and fires `LoreCollectedEvent` on first collection) |
| `/rpglore codex remove <targets> <book_id>` | Level 2 (OP) | Removes a book from target players' Codex collections, including banked spares, read status, favorites, and discovery time |
| `/rpglore codex reset <targets>` | Level 2 (OP) | Clears all collected books, spares, read flags, favorites, and discovery timestamps for target player(s) |

## Reloading config books vs. datapacks

RPG Lore merges two independent layers (`datapack` base + `config` override), and each reload command refreshes its own layer:

- **`/rpglore reload`** rescans **only** `config/rpg_lore/books/` from disk and merges it onto the active datapack layer in memory. It prints a summary in chat showing counts for **loaded**, **added**, **changed**, **removed**, **overrides**, **warnings**, and **errors**, prunes stale entries, and resyncs affected online players.
- **`/reload`** (vanilla server resource reload) rescans **only** the **datapack** layer (`data/<namespace>/rpg_lore/books/*.json`) via `DatapackLoreReloadListener` and re-merges it with the **already-loaded** config layer in memory—it does **not** re-read `config/rpg_lore/books/` from disk. It logs a reload summary to `latest.log`, and `OnDatapackSyncEvent` prunes stale entries and resyncs affected online players.
- **Edited both layers?** Run both `/reload` (for datapacks) and `/rpglore reload` (for config files).
- **Resilience:** If `config/rpg_lore/books/` becomes missing or unreadable while books are already loaded, `/rpglore reload` keeps the previous live catalog active and prints `Previous catalog remains active.` in chat.

## Validation output

`/rpglore validate` inspects the validation reports captured during the **most recent load or reload** of both layers (datapack layer from world start or `/reload`; config layer from world start or `/rpglore reload`) without triggering a reload or modifying the live catalog. After editing files on disk, run `/rpglore reload` (for config) or `/reload` (for datapacks) first, then run `/rpglore validate` to review diagnostics:

```text
/rpglore validate
```

- Prints each source prefixed with `[datapack]` or `[config]`, followed by `<N> sources scanned, <N> valid, <N> warnings, <N> errors` and `<N> config override(s)`.
- Detailed per-source diagnostics are written to `latest.log`.

Running `/rpglore validate <book_id>` prints every diagnostic directly in chat as well as `latest.log`, including severity (`INFO`, `WARNING`, `ERROR`), source path with 1-based `line:column` (when available), JSON path, expected vs. actual types, and typo suggestions:

```text
/rpglore validate rpg_lore:the_fallen_kingdom
```

If both a datapack and config file define the same `<book_id>`, `/rpglore validate <book_id>` inspects the winning **config** report first. Failed definitions can also be inspected by ID if the parser resolved their `id` before hitting the error.

## Notes on player collection and Codex admin commands

![RPG Lore screenshot showing collection status chat in Minecraft](/screenshots/docs/rpg-lore/rpglore-collection-status-chat.webp "Inspect personal collection totals with /rpglore collection or audit a player's Codex via /rpglore codex status.")

- `/rpglore give <targets> <book_id>` defaults `track` to `false` so operator testing does not lock players out of `max_copies_per_player` mob drops. Pass `true` if you want the gift counted against that cap.
- If `/rpglore give` or `/rpglore codex give` targets a player with a full inventory, the item spawns at their feet with no pickup delay.
- `/rpglore codex add` routes through `LoreAcquisitionService.collect(..., COMMAND)`. Books with `"codex_exclude": true` are never added to the Codex, and nothing is added when `codex.enabled = false`.
- `/rpglore codex reset` clears a player's collected entries, spares, read flags, favorites, and discovery timestamps, while intentionally preserving their `has_codex` first-join grant flag and duplicate preference.
