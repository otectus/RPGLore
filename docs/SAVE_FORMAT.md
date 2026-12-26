# Save format, DataComponents, and NBT reference

RPG Lore persists server-side tracking data into two `SavedData` `.dat` files inside the overworld's `data/` folder, plus lightweight item metadata stored as **DataComponents** on **NeoForge `1.21.1` (`v2.2.2`)** or **item NBT** on **Forge `1.20.1` (`v2.2.2`)**. All access runs on the server main thread.

## Codex save file (`data/rpg_lore_codex.dat`)

Stores per-player Codex collections, spare banks, read/favorite status, discovery times, preferences, and soul-bound death stashes. The `SavedData` schema is identical across NeoForge `1.21.1` and Forge `1.20.1`.

### Root NBT tags

| Tag | Type | Description |
|---|---|---|
| `version` | `Int` | Save format version (currently `2`; informational on load) |
| `players` | `Compound` | Map of player UUID string -> player state compound |

### Per-player tags (`players.<uuid>`)

| Key | Type | Meaning |
|---|---|---|
| `collected` | `List<String>` | Book IDs permanently unlocked in the player's Codex |
| `copies` | `Compound` | Banked spare copies per book ID (`<book_id>` -> `Int`, capped at `99`) |
| `read` | `List<String>` | Collected book IDs the player has opened at least once |
| `favorites` | `List<String>` | Collected book IDs starred as favorites |
| `discovered` | `Compound` | World `gameTime` (`Long`) when each book was first collected (`0` / absent if unknown) |
| `prevent_duplicates` | `Byte` (`Boolean`) | `true` = leave duplicate books on the ground; `false` = absorb as spare copies |
| `has_codex` | `Byte` (`Boolean`) | `true` once the player has received their first-join Codex grant |
| `pending_codex` | `Compound` *(optional)* | Present while a soul-bound Codex is stashed between death and respawn/login. Holds `stack` (`ItemStack` compound encoded via `ItemStack.saveOptional` on `1.21.1` / `ItemStack.save` on `1.20.1`) plus optional `curio_slot` (`String`) and `curio_index` (`Int`) |

### Invariants and v1 migration

- `read`, `favorites`, and `discovered` only contain book IDs present in `collected`.
- Removing a book (`/rpglore codex remove`) or pruning stale/excluded books after reload retains/clears across all five per-book structures simultaneously.
- **Version 1 -> Version 2 migration:** Automatic per player on load. If the `read` list tag is missing (saves from `2.1.x`), `read` is initialized as a copy of `collected` so returning players are not flooded with unread indicators. Missing `favorites` and `discovered` tags default to empty.

## Per-player copy limit file (`data/rpg_lore_tracking.dat`)

Tracks how many times each player has received a specific book via:
- Mob drops with `max_copies_per_player >= 0`
- `/rpglore give <targets> <book_id> true`
- Advancement rules with `"delivery": "inventory"` (enforces cap `1`)

### Root & per-player NBT tags

| Path | Type | Description |
|---|---|---|
| `players` | `Compound` | Map of player UUID string -> book counts compound |
| `players.<uuid>.<book_id>` | `Int` | Total tracked deliveries of `<book_id>` to that player |

On world start and after reloads (`/rpglore reload` or `/reload`), entries for book IDs no longer present in `LoreBookRegistry.getAllBookIds()` are pruned, and empty player records are removed.

## Item storage — NeoForge `1.21.1` (`v2.2.2` DataComponents)

### Lore Codex (`rpg_lore:lore_codex`)

`LoreCodexItem` caches lightweight tooltip fields in the `rpg_lore:codex_summary` DataComponent (`CodexSummary`), kept synced by `CodexService`:

| Field | Type | Default | Description |
|---|---|---|---|
| `collected_count` | `Int` | `0` | Count of collected books that are still Codex-eligible |
| `total_count` | `Int` | `0` | Total number of Codex-eligible books currently loaded |
| `prevent_duplicates` | `Boolean` | `false` | Cached duplicate-handling flag for item tooltip display |

### Lore Book (`rpg_lore:lore_book`)

A populated Lore Book carries vanilla's `minecraft:written_book_content` component (`title` bounded to <=32 chars for vanilla codec/lectern safety, `author`, `generation` `0..3`, `pages`, `resolved: true`) plus RPG Lore's `rpg_lore:lore_meta` DataComponent (`LoreMeta`):

| Field | Type | Default | Introduced | Description |
|---|---|---|---|---|
| `lore_id` | `String` | *(required)* | `1.0.0` | Book registry ID (required for Codex auto-collection on pickup) |
| `title_color` | `String` *(optional)* | — | `1.0.0` | 6-char hex color |
| `author_color` | `String` *(optional)* | — | `1.0.0` | 6-char hex color |
| `description` | `String` *(optional)* | — | `1.0.0` | Tooltip description text |
| `description_color` | `String` *(optional)* | — | `1.0.0` | 6-char hex color |
| `hide_generation` | `Boolean` | `false` | `1.0.0` | `true` hides the generation tooltip line |
| `title` | `String` *(optional)* | — | `2.2.2` | Full untruncated book title (supports titles >32 chars; falls back to `written_book_content.title` for `1.0.0` stacks) |
| `show_glint` | `Boolean` | `true` | `2.2.2` | Controls item enchantment glint (`false` when no `lore_meta` is present) |
| `category` | `String` *(optional)* | — | `2.2.2` | Book category |
| `codex_exclude` | `Boolean` | `false` | `2.2.2` | `true` skips Codex auto-collection on pickup |

**NeoForge `1.0.0` upgrade compatibility:** Because the six `1.0.0` fields keep their exact codec names and all four `2.2.2` fields are optional with safe defaults, existing `1.0.0` `rpg_lore:lore_book` items decode seamlessly on world load without conversion or data loss.

## Item storage — Forge `1.20.1` (`v2.2.2` Item NBT)

### Lore Codex (`rpg_lore:lore_codex`)

| Tag | Type | Description |
|---|---|---|
| `codex_collected_count` | `Int` | Count of collected books that are still Codex-eligible |
| `codex_total_count` | `Int` | Total number of Codex-eligible books currently loaded |
| `codex_prevent_duplicates` | `Byte` (`Boolean`) | Cached duplicate-handling flag for item tooltip display |

### Lore Book (`rpg_lore:lore_book`)

| Tag | Type | Description |
|---|---|---|
| `lore_id` | `String` | Book registry ID (required for Codex auto-collection on pickup) |
| `title` | `String` | Book title |
| `author` | `String` | Author name |
| `generation` | `Int` | `0`–`3` (incremented on spare copy extraction, capped at `3`) |
| `resolved` | `Byte` | `1` (vanilla written-book resolution marker) |
| `pages` | `List<String>` | JSON text component strings (required to open the reader) |
| `lore_title_color` | `String` *(optional)* | 6-char hex color |
| `lore_author_color` | `String` *(optional)* | 6-char hex color |
| `lore_description` | `String` *(optional)* | Tooltip description text |
| `lore_description_color` | `String` *(optional)* | 6-char hex color |
| `lore_hide_generation` | `Byte` *(optional)* | `true` hides the generation tooltip line |
| `lore_show_glint` | `Byte` | Controls item enchantment glint (`true` by default when NBT exists) |
| `lore_category` | `String` *(optional)* | Book category |
| `lore_codex_exclude` | `Byte` *(optional)* | `true` skips Codex auto-collection on pickup |
