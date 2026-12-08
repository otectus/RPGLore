# Commands

All RPG Lore commands start with `/rpglore`. Operator commands require **permission level 2** (cheats enabled in singleplayer); `/rpglore collection` is available to **every player**.

## Command reference

| Command | Permission | Description |
|---|---|---|
| `/rpglore reload` | Level 2 (OP) | Rescans `config/rpg_lore/books/` and merges it onto the active datapack layer, prunes stale tracking data, and resyncs affected online players |
| `/rpglore validate` | Level 2 (OP) | Validates every source across both datapack and config layers without reloading |
| `/rpglore validate <book_id>` | Level 2 (OP) | Runs full diagnostics for a single book definition and prints every message to chat and the server log |
| `/rpglore give <targets> <book_id> [track]` | Level 2 (OP) | Gives a physical Lore Book item to target player(s). Set `track` to `true` to count toward `max_copies_per_player` (defaults to `false`) |
| `/rpglore list` | Level 2 (OP) | Lists every currently loaded book ID, title, and category |
| `/rpglore collection` | Level 0 (All) | Displays your own Codex progress (`collected / total`) and collected book titles (players only) |
| `/rpglore codex give <targets>` | Level 2 (OP) | Gives a Lore Codex item with a pre-synced tooltip cache to target player(s) |
| `/rpglore codex status <target>` | Level 2 (OP) | Shows a single player's Codex progress, duplicate mode, and collected book IDs |
| `/rpglore codex add <targets> <book_id>` | Level 2 (OP) | Adds a book directly to target players' Codex collections (respects `codex.enabled` and `codex_exclude`, and fires `LoreCollectedEvent` on first collection) |
| `/rpglore codex remove <targets> <book_id>` | Level 2 (OP) | Removes a book from target players' Codex collections, including banked spares, read status, favorites, and discovery time |
| `/rpglore codex reset <targets>` | Level 2 (OP) | Clears all collected books, spares, read flags, favorites, and discovery timestamps for target player(s) |

## Reloading vs. datapacks

- **`/rpglore reload`** scans **only** `config/rpg_lore/books/`. It is the fastest way to iterate on config-folder books, and prints a summary showing counts for **loaded**, **added**, **changed**, **removed**, **overrides**, **warnings**, and **errors**.
- **`/reload`** (vanilla server resource reload) rescans **datapack** books (`data/<namespace>/rpg_lore/books/*.json`) as well as the config layer, logs the reload summary to `latest.log`, and resyncs online players.
- If `config/rpg_lore/books/` becomes unreadable or goes missing while books are already loaded, `/rpglore reload` keeps the previous live catalog active and warns you in chat.

## Validation output

Running `/rpglore validate` inspects all loaded and failed entries from both layers without changing the live catalog:

```text
/rpglore validate
```

- Prints each source prefixed with `[datapack]` or `[config]`, followed by the total sources scanned, valid count, warning count, error count, and number of config overrides.
- Detailed per-source diagnostics are written to `latest.log`.

Running `/rpglore validate <book_id>` prints every diagnostic directly in chat as well as the log, including severity (`INFO`, `WARNING`, `ERROR`), source path with 1-based `line:column` (when available), JSON path, expected vs. actual types, and typo suggestions:

```text
/rpglore validate rpg_lore:the_fallen_kingdom
```

## Notes on Codex admin commands

- `/rpglore give <targets> <book_id>` defaults `track` to `false` so operator testing does not lock players out of `max_copies_per_player` mob drops. Pass `true` if you want the gift counted against that cap.
- If `/rpglore give` or `/rpglore codex give` targets a player with a full inventory, the item spawns at their feet with no pickup delay.
- `/rpglore codex add` routes through `LoreAcquisitionService.collect(..., COMMAND)`. Books with `"codex_exclude": true` are never added to the Codex, and nothing is added when `codex.enabled = false`.
- `/rpglore codex reset` clears a player's collected entries, spares, read flags, favorites, and discovery timestamps, while intentionally preserving their `has_codex` first-join grant flag and duplicate preference.
