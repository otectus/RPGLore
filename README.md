# RPG Lore

A data-driven lore book mod for Minecraft. Define custom books via simple JSON files or datapacks and distribute them through mob drops, loot tables, and advancements—then collect and read them in the **Lore Codex**.

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1%20%7C%201.21.1-green)
![Forge](https://img.shields.io/badge/Forge%201.20.1-v2.2.2-orange)
![NeoForge](https://img.shields.io/badge/NeoForge%201.21.1-v1.0.0%20(legacy)-lightgrey)
![Java](https://img.shields.io/badge/Java-17%20%7C%2021-blue)
![License](https://img.shields.io/badge/License-MIT-yellow)

> **Platform & Version Scope:**
> - **Forge 1.20.1 (`v2.2.2`, `rpg_lore-2.2.2.jar` — current main release, Java 17):** Full 2.x feature set, including the Lore Codex browser overhaul, compact crimson icon ribbon tabs, datapack lore definitions, loot-table and advancement acquisition, interactive page text, `/rpglore validate`, Curios API slot support, lectern/bookshelf integration, and the public Java API.
> - **NeoForge 1.21.1 (`v1.0.0`, `rpg_lore-1.0.0_1.21.1-neoforge.jar` — legacy initial release, Java 21):** Published on CurseForge as the initial 1.0.0 build only (basic config-folder JSON lore books and mob drops). It does **not** include the 2.x Lore Codex, datapack loading, loot-table/advancement acquisition, Curios integration, interactive book reader overhaul, or `/rpglore validate`. All 2.x Codex, datapack, and UI features documented below apply to **Forge 1.20.1 (`v2.2.2`)**.

## Features (Forge 1.20.1 `v2.2.2`)

- **JSON-defined lore books** -- add, edit, or remove books without recompiling. Each top-level `.json` file in `config/rpg_lore/books/` or datapack entry under `data/<namespace>/rpg_lore/books/<path>.json` becomes a lore book.
- **Multiple acquisition routes** -- books drop from mobs (`entity_drop` / `drop_conditions`), inject into named non-entity loot tables (`loot_table`: chests, fishing, gameplay), and reward advancements (`advancement`). Rules are additive, so the same book can acquire through any or all methods.
- **Conditional drops** -- control which mobs drop which books based on entity type, entity tags, biome, biome tags, dimension, time of day, weather, Y-level, player-kill requirement, and per-player copy caps.
- **Lore Codex** -- a soul-bound personal library that absorbs Lore Books on pickup (keeping your inventory clear) and banks duplicate pickups as extractable spare copies (up to 99 per book).
- **Codex browser overhaul (`2.2.2`)** -- compact crimson swallowtail icon ribbon tabs (Category tag, Filter funnel, Sort bars + arrow) with gold active trim and left/right/Shift-click cycling; framed parchment search bar with clickable clear (`×`) button searching titles, authors, categories, and tags; filters for All, Collected, Unread, Favorites, and Missing; sorting by Default (unread first), Title, Category, or Recent; crimson wax-seal unread markers, antique padlock icons on uncollected entries, persistent favorites, automatic parchment contrast clamping (`CodexColorUtil`), 8 entries per page, keyboard navigation, and remembered view state.
- **Custom book reader & auto-generated title page** -- every Lore Book opens on a dedicated title page inside an ornamental bookplate frame with gold-accented corner brackets, auto-scaled bold title (up to two lines, `1.5×` base scaled from `1.0×` down to `0.75×`), diamond fleuron divider, and centered regular-weight author in parchment-contrasted ink. Content pages feature custom dark-ink arrows, an editorial hairline, adaptive line spacing (`11px` down to `9px`), and link hover highlights.
- **Interactive text in pages** -- hover tooltips (`show_text`) and click events (`suggest_command`, `copy_to_clipboard`, `open_url`, `change_page` with target page hover preview) work in content pages; `run_command` is off by default and gated by `reader.allowRunCommandClicks = true` (with `open_file` always blocked).
- **Lecterns & Chiseled Bookshelves** -- both `rpg_lore:lore_book` and `rpg_lore:lore_codex` can be placed on vanilla Lecterns and stored in Chiseled Bookshelves (`minecraft:bookshelf_books`).
- **Tooltip styling & appearance** -- bold colored title, bold colored author, italic description, generation label (`Original` / `Copy` / `Copy of Copy` / `Tattered`), and configurable per-book enchantment glint (`show_glint`).
- **Optional Curios API support** -- equip the Lore Codex in a dedicated `Codex` Curios slot (soft dependency; works without Curios installed).
- **In-game commands** -- hot-reload config books, inspect validation diagnostics, give books, list books, view your collection, and administer Codex data.
- **Looting scaling** -- optionally increase `globalDropChance` by `+0.01` (`+1%`) per Looting level on the killing tool.
- **60 languages** -- localized across 60 locale files covering item names, Codex UI, ribbons, Curios slot labels, keybinds, tooltips, and command output.

## Requirements

| Variant | Minecraft | Mod Loader | Java | RPG Lore Version | Notes |
|---|---|---|---|---|---|
| **Forge 1.20.1** *(primary)* | `1.20.1` (`[1.20.1,1.21)`) | Forge `[47,)` (built on `47.3.0`) | Java `17` | `2.2.2` (`rpg_lore-2.2.2.jar`) | Full 2.x Lore Codex, datapacks, acquisition rules, UI polish; network protocol `3` (both sides required) |
| **NeoForge 1.21.1** *(legacy)* | `1.21.1` | NeoForge | Java `21` | `1.0.0` (`rpg_lore-1.0.0_1.21.1-neoforge.jar`) | Legacy initial release only; no 2.x Codex, datapack, Curios, or UI parity |

- **Optional (Forge 1.20.1 `v2.2.2`):** Curios API `[5,)` (tested against `5.4.7+1.20.1`) -- enables a dedicated `Codex` equipment slot.

## Documentation

Full guides for players, server owners, and pack makers live in the [documentation hub](docs/README.md) (written for **Forge 1.20.1 `v2.2.2`**, with legacy NeoForge 1.21.1 `1.0.0` differences noted throughout):

- [Getting Started](docs/GETTING_STARTED.md) -- installation, requirements, controls, and your first 10 minutes
- [Lore Books & Reading](docs/LORE_BOOKS_AND_READING.md) -- custom title pages, interactive text, lecterns, bookshelves, and acquisition routes
- [The Lore Codex](docs/LORE_CODEX.md) -- soul-bound storage, spare banking, copy extraction, search, and icon ribbon filters
- [Pack Authors](docs/PACK_AUTHORS.md) -- JSON book schema, datapacks, mob/chest/advancement rules, and validation
- [Interactive Text](docs/INTERACTIVE_TEXT.md) -- JSON text components, hover tooltips, click events, and `run_command` gating
- [Configuration](docs/CONFIGURATION.md) & [Commands](docs/COMMANDS.md) -- full `server.toml` / `client.toml` and `/rpglore` reference
- [Compatibility](docs/COMPATIBILITY.md) & [Save Format](docs/SAVE_FORMAT.md) -- Curios, multiplayer protocol sync, Java API, and NBT schemas
- [FAQ & Troubleshooting](docs/FAQ.md) -- common questions and diagnostics checklist

## Getting Started (Forge 1.20.1 `v2.2.2`)

1. Install the mod in your `mods/` folder on both client and server.
2. Start the server (or singleplayer world) once. The mod creates:
   - `<world>/serverconfig/rpg_lore/server.toml` -- per-world server settings (drops, acquisition, Codex, reader); copy to `defaultconfigs/rpg_lore/server.toml` to apply defaults to new worlds
   - `config/rpg_lore/client.toml` -- client display settings
   - `config/rpg_lore/books/` -- lore book definitions folder with an example book (`the_fallen_kingdom.json`) and an auto-maintained `_README.txt`
3. Add your own `.json` files to `config/rpg_lore/books/` (top-level files only) or ship books in datapacks at `data/<namespace>/rpg_lore/books/<path>.json`.
4. Use `/rpglore reload` in-game to hot-reload config book definitions (use `/reload` to reload datapack books), and `/rpglore validate [book_id]` to inspect diagnostics from the loaded layers.
5. Players receive a Lore Codex on first join (configurable). Right-click to browse your collection, or bind the optional **Open Lore Codex** keybind in Controls.

## Book Definition Format (Forge 1.20.1 `v2.2.2`)

Each top-level `.json` file in `config/rpg_lore/books/` defines one lore book. The filename (minus `.json`) becomes the book's internal ID, prefixed with `rpg_lore:` unless overridden by `"id"`.

### Fields

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `format_version` | int | No | `1` | Schema version; only `1` is supported |
| `id` | string | No | *(derived)* | Override the book's `ResourceLocation` ID (otherwise `rpg_lore:<filename>` or `<namespace>:<path>`) |
| `title` | string | Yes | -- | Book title displayed in-game (titles >48 chars log a warning but still load) |
| `author` | string | No | `"Unknown"` | Author name |
| `generation` | int | No | `0` | `0` = Original, `1` = Copy, `2` = Copy of Copy, `3` = Tattered (clamped to `0..3`) |
| `weight` | number | No | `1.0` | Selection weight when multiple books compete (clamped to minimum `0.01`) |
| `pages` | array | Yes | -- | Page content (plain strings, inline JSON component objects, or serialized JSON strings; capped at `200` pages) |
| `acquisition` | array | No | *(none)* | Array of additive acquisition rule objects (`entity_drop`, `loot_table`, `advancement`) |
| `tags` | array | No | `[]` | Searchable keywords for Codex search (trimmed; blank/non-string entries dropped) |
| `discovery_hint` | string | No | *(none)* | Hint shown on uncollected Codex entries when `codex.enableDiscoveryHints = true` |
| `series` | string | No | *(none)* | Series name shown in the Codex entry tooltip |
| `series_order` | int | No | `0` | Position within the series (negative values clamp to `0`) |

### Appearance Fields (all optional)

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `title_color` | string | `"FFFF55"` | 6-digit hex color (leading `#` optional) for item name, title page, and Codex row (darkened on parchment for contrast; Codex rows use dark manuscript ink when omitted) |
| `author_color` | string | `"AAAAAA"` / `"555555"` | 6-digit hex color (`#AAAAAA` in item tooltips; `#555555` raw default clamped to deep sepia on the title page) |
| `description` | string | *(none)* | Brief italic description shown in the item tooltip below `----------` |
| `description_color` | string | `"55FFFF"` | 6-digit hex color for the description |
| `hide_generation` | bool | `false` | Suppress the generation label in the item tooltip |
| `show_glint` | bool | `true` | Show enchantment glint on the item |
| `category` | string | *(none)* | Category for grouping books under the Codex Category ribbon and `/rpglore list` |
| `codex_exclude` | bool | `false` | Exclude this book from the Lore Codex (pickups go straight to inventory) |

### Drop Conditions (all optional)

Nested inside a legacy `"drop_conditions"` object at the book's top level, or inside an `"entity_drop"` entry in `"acquisition"`. Omitted fields match everything.

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `require_player_kill` | bool | `true` | Must the mob be killed by a player? |
| `base_chance` | number | *(global)* | Override drop chance (`0.0`--`1.0`) for this book (`chance` is an alias inside `entity_drop`) |
| `max_copies_per_player` | int | `-1` | Max times a player can receive this book via mob drops (`-1` = unlimited; not enforced on `loot_table` rules) |
| `mob_types` | array | *(any)* | Entity type IDs, e.g. `["minecraft:zombie"]` |
| `mob_tags` | array | *(any)* | Entity type tags (without `#`), e.g. `["minecraft:undead"]` |
| `biomes` | array | *(any)* | Biome IDs, e.g. `["minecraft:plains"]` |
| `biome_tags` | array | *(any)* | Biome tags (without `#`), e.g. `["minecraft:is_overworld"]` |
| `dimensions` | array | *(any)* | Dimension IDs, e.g. `["minecraft:overworld"]` |
| `min_y` / `max_y` | int | *(any)* | Inclusive Y-coordinate range for the kill location |
| `time` | string | `"ANY"` | `"ANY"`, `"DAY_ONLY"`, or `"NIGHT_ONLY"` |
| `weather` | string | `"ANY"` | `"ANY"`, `"CLEAR_ONLY"`, `"RAIN_ONLY"`, or `"THUNDER_ONLY"` |

## Acquisition Methods (Forge 1.20.1 `v2.2.2`)

Books acquire through one or more acquisition rules; rules are additive, so a book can drop from mobs, appear in chests, and be granted by advancements simultaneously. Legacy `drop_conditions` continues to work unchanged and becomes an `entity_drop` rule.

> **Important fallback rule:** If a book defines **neither** `drop_conditions` **nor** any `"type": "entity_drop"` rule inside `"acquisition"`, RPG Lore automatically adds a default `entity_drop` rule for backward compatibility—even if `"acquisition"` has `loot_table` or `advancement` rules. To make a book chest-only or advancement-only (never dropping from mobs), include `{ "type": "entity_drop", "base_chance": 0.0 }` inside `"acquisition"`.

### Entity Drops (from mob kills)

Declare `drop_conditions` at the top level or `"type": "entity_drop"` entries inside `"acquisition"`. Inside `entity_drop`, `chance` is an alias for `base_chance` (if both appear, `chance` wins with a warning).

```json
{
  "type": "entity_drop",
  "mob_types": ["minecraft:zombie", "minecraft:skeleton"],
  "require_player_kill": true,
  "base_chance": 0.1
}
```

### Loot Table Injection

Insert a book into named non-entity loot tables (chests, fishing, gameplay tables). Each table generation yields at most one lore book, selected by weight among candidates that pass their chance roll. Entity death tables (`entities/*`) are skipped here so mob drops stay with `entity_drop`.

```json
{
  "type": "loot_table",
  "loot_tables": ["minecraft:chests/simple_dungeon", "minecraft:chests/desert_pyramid"],
  "chance": 0.5,
  "weight": 2.0
}
```

| Key | Type | Default | Notes |
|-----|------|---------|-------|
| `loot_tables` | array | *(required)* | Valid loot table `ResourceLocation` IDs to inject into |
| `chance` | number | `1.0` | Probability this rule enters the pool per table generation (`0.0`--`1.0`) |
| `weight` | number | `1.0` | Rule selection weight (multiplied by `book.weight` when `drops.enablePerBookWeights = true`) |

### Advancement Delivery

Grant a book when a player earns any of the listed advancements. Codex delivery adds the book permanently to the collection; inventory delivery gives a physical copy once per player per book (a revoke and re-grant of the advancement cannot mint a duplicate), dropping it at the player's feet if the inventory is full.

```json
{
  "type": "advancement",
  "advancements": ["minecraft:story/root", "minecraft:story/enter_the_end"],
  "delivery": "codex"
}
```

| Key | Type | Default | Notes |
|-----|------|---------|-------|
| `advancements` | array | *(required)* | Valid advancement `ResourceLocation` IDs to trigger on |
| `delivery` | string | `"codex"` | `"codex"` (adds to collection) or `"inventory"` (physical copy once) |

### Example

```json
{
  "title": "The Ancient Battle",
  "author": "Unknown Chronicler",
  "generation": 0,
  "weight": 5,
  "title_color": "FFD700",
  "description": "A faded account of a great battle fought long ago.",
  "category": "History",
  "drop_conditions": {
    "mob_types": ["minecraft:zombie", "minecraft:skeleton"],
    "biome_tags": ["minecraft:is_overworld"],
    "time": "NIGHT_ONLY"
  },
  "pages": [
    "Long ago, in these very fields...",
    "The battle raged for three days..."
  ]
}
```

Pages can be plain strings (auto-wrapped), inline JSON objects, or serialized JSON text component strings:

```json
"pages": [
  { "text": "Chapter 1\n\nIt began with a whisper...", "color": "dark_red", "bold": true }
]
```

## Datapack Lore (Forge 1.20.1 `v2.2.2`)

Datapacks can define lore books alongside configuration files. A datapack file at `data/<namespace>/rpg_lore/books/<path>.json` becomes a book with the ID `<namespace>:<path>` (e.g. `data/my_pack/rpg_lore/books/history/fall_of_ardath.json` defines `my_pack:history/fall_of_ardath`) unless the JSON itself declares an `id` field. Subfolders are supported in datapacks (while `config/rpg_lore/books/` scans top-level `.json` files only).

The `config/rpg_lore/books/` directory always takes precedence. A config definition with the same ID as a datapack book overrides it; every override is logged at `INFO` level so you can track which packs are being shadowed.

- **`/reload`** (vanilla server resource reload) rescans the **datapack** layer and merges it with the already-loaded config layer in memory, logging a summary to `latest.log` and resyncing online players.
- **`/rpglore reload`** rescans the **config** layer (`config/rpg_lore/books/`) and merges it onto the already-loaded datapack layer, printing a detailed reload report in chat.
- If you edit both datapack and config files, run both `/reload` and `/rpglore reload`.

Each book definition may include an optional `format_version` field (integer). Only version `1` is supported; omitting the field defaults to `1`. Any other value is an error and blocks the book from loading.

Use `/rpglore validate` or `/rpglore validate <book_id>` (OP level 2) to inspect diagnostics captured from both layers without triggering a reload (run `/rpglore reload` or `/reload` first after editing files on disk).

## Lore Codex (Forge 1.20.1 `v2.2.2`)

The Lore Codex (`rpg_lore:lore_codex`) is a soul-bound item that stores and tracks your lore book collection.

- **Books stored in the Codex** -- when you pick up a non-excluded Lore Book while carrying a Codex, it feeds into the Codex instead of your inventory. The physical item is consumed and the book becomes accessible from the Codex GUI.
- **Banked spare copies** -- the first copy of a book becomes a permanent, readable *master* entry. Additional duplicates you pick up are banked as extractable *spare copies* (capped at `99` per book), absorbed with a distinct lower-pitch sound (`0.8` vs `1.2`).
- **Auto-granted & soul-bound** -- granted on first login (configurable), kept through death (stashed from inventory or Curios slots and restored on respawn or next login when `keepInventory` is false), and protected from accidental `Q` drops.
- **Compact icon-only ribbon tabs** -- three crimson swallowtail tabs along the right edge control **Category** (tag icon), **Filter** (funnel icon: All, Collected, Unread, Favorites, Missing), and **Sort** (bars + arrow icon: Default, Title, Category, Recent), with gold active trim/clasp highlights, smooth hover slide, and left-click / right-click / Shift+click cycling.
- **Browse, search, and read** -- 8 entries per page with live search across titles, authors, categories, and tags, a clickable clear (`×`) button, crimson wax-seal unread markers, antique padlock icons for uncollected entries, persistent favorite stars, detailed entry tooltips (including series and optional discovery hints), and automatic parchment contrast clamping (`CodexColorUtil`). The item tooltip (`Lore Codex`) and `/rpglore collection` display your `Collected: X / Y` progress.
- **Extract physical copies** -- click a row's active copy icon (hover to see exact spare count; greyed when `0` spares remain) to extract a physical copy into your inventory (generation incremented by `+1`, capped at `3` / *Tattered*). The master entry is never consumed.
- **Duplicate handling** -- toggle the top-right Duplicates button to absorb duplicate pickups as spare copies (default) or leave duplicates on the ground.
- **Keyboard navigation & keybind** -- `Ctrl+F` focuses search, `Esc` unfocuses search or closes the screen, arrow keys paginate or move selection, and `Enter` opens the highlighted book. View state is preserved when returning from a book. Bind the optional **Open Lore Codex** hotkey (unbound by default) in Controls to open the Codex from inventory or a Curios slot.
- **Curios & vanilla furniture** -- equip the Codex in a dedicated `Codex` Curios slot when Curios API is installed, or place it on a Lectern / store it in a Chiseled Bookshelf.

## Integrating with RPG Lore (Forge 1.20.1 `v2.2.2`)

Other mods can grant lore books to players or listen for first-time collection events via the public API (server main thread only).

### Granting Books

Call `LoreAcquisitionService.collect()` on the server thread to add a book to a player's Codex:

```java
import com.rpglore.acquisition.LoreAcquisitionService;
import com.rpglore.acquisition.LoreAcquisitionService.LoreAcquisitionSource;
import net.minecraft.server.level.ServerPlayer;

ServerPlayer player = /* ... */;
LoreAcquisitionService.CollectResult result =
    LoreAcquisitionService.collect(player, "rpg_lore:my_book", LoreAcquisitionSource.API);
if (result == LoreAcquisitionService.CollectResult.NEWLY_COLLECTED) {
    // First time -- the player got the book
}
```

The `CollectResult` enum returns `NEWLY_COLLECTED` (first acquisition, fires event), `ALREADY_COLLECTED` (no change), `NOT_FOUND` (invalid book ID), `EXCLUDED` (book marked `codex_exclude`), or `CODEX_DISABLED` (feature turned off in config).

### Listening for Collection Events

Subscribe to `LoreCollectedEvent` on `MinecraftForge.EVENT_BUS` to react when a player collects a book for the first time:

```java
import com.rpglore.acquisition.LoreCollectedEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MOD_ID)
public class MyEventHandler {
    @SubscribeEvent
    public static void onBookCollected(LoreCollectedEvent event) {
        ServerPlayer player = event.getPlayer();
        ResourceLocation loreId = event.getLoreId();
        LoreAcquisitionSource source = event.getSource();
        // Handle the collection
    }
}
```

## Commands (Forge 1.20.1 `v2.2.2`)

| Command | Permission | Description |
|---------|------------|-------------|
| `/rpglore reload` | Level 2 (OP) | Reload book definitions from `config/rpg_lore/books/` and merge with the active datapack layer; displays change counts |
| `/rpglore validate [book_id]` | Level 2 (OP) | Inspect captured validation diagnostics across both layers (or full diagnostics for one book) without reloading |
| `/rpglore give <targets> <book_id> [track]` | Level 2 (OP) | Give a book to player(s); optional `true` to count against `max_copies_per_player` (default: `false`) |
| `/rpglore list` | Level 2 (OP) | List all loaded book definitions with their categories |
| `/rpglore collection` | Level 0 (All) | View your own lore book collection (players only) |
| `/rpglore codex give <targets>` | Level 2 (OP) | Give a Lore Codex item with pre-synced tooltip counts to player(s) |
| `/rpglore codex status <target>` | Level 2 (OP) | View a player's Codex collection and duplicate handling mode |
| `/rpglore codex add <targets> <book_id>` | Level 2 (OP) | Add a book to player(s)' Codex (respects `codex.enabled` and `codex_exclude`) |
| `/rpglore codex remove <targets> <book_id>` | Level 2 (OP) | Remove a book (and its spares, read/favorite flags, and discovery time) from player(s)' Codex |
| `/rpglore codex reset <targets>` | Level 2 (OP) | Clear all collected books and per-book state from player(s)' Codex |

## Server Configuration (Forge 1.20.1 `v2.2.2`)

`<world>/serverconfig/rpg_lore/server.toml` (copy to `defaultconfigs/rpg_lore/server.toml` to apply defaults to newly created worlds)

### `[drops]`

| Setting | Default | Range | Description |
|---------|---------|-------|-------------|
| `globalDropChance` | `0.05` | `0.0`--`1.0` | Base drop chance for books without an explicit `base_chance`/`chance` override |
| `onlyHostileMobs` | `true` | `true`/`false` | Only hostile mobs (`MobCategory.MONSTER`) drop books |
| `maxBooksPerKill` | `1` | `1`--`10` | Max different books per kill across both override and global-pool books |
| `enablePerBookWeights` | `true` | `true`/`false` | Use per-book `weight` for drop selection (and `loot_table` weight scaling) |
| `lootScaling` | `false` | `true`/`false` | Looting enchantment adds `+0.01` (`+1%`) per level to `globalDropChance` |
| `allowNonPlayerKills` | `false` | `true`/`false` | Allow non-player kills to trigger drops (for rules with `require_player_kill: false`) |

### `[acquisition]`

| Setting | Default | Description |
|---------|---------|-------------|
| `enableEntityDrops` | `true` | Allow books with `entity_drop` / `drop_conditions` rules to drop from mob kills |
| `enableLootTables` | `true` | Allow books with `loot_table` rules to inject into named non-entity loot tables |
| `enableAdvancements` | `true` | Allow books with `advancement` rules to be granted when players earn advancements |

### `[codex]`

| Setting | Default | Description |
|---------|---------|-------------|
| `enabled` | `true` | Enable the Lore Codex feature |
| `soulbound` | `true` | Codex is kept on death (when `keepInventory` is false) and cannot be dropped |
| `autoCollect` | `true` | Auto-register non-excluded books in the Codex on pickup |
| `grantOnFirstJoin` | `true` | Give players a Codex on first login |
| `allowCopy` | `true` | Allow extracting banked spare copies from the Codex |
| `allowDuplicatePrevention` | `true` | Allow the duplicate handling toggle in the Codex GUI |
| `revealUncollectedNames` | `false` | Show uncollected book names in gray (vs. `"???"`) |
| `enableDiscoveryHints` | `true` | Show discovery hints on uncollected Codex entries when defined by books |

### `[reader]`

| Setting | Default | Description |
|---------|---------|-------------|
| `allowRunCommandClicks` | `false` | Allow `run_command` click events inside lore book text. Off by default because lore packs are third-party content. |

## Client Configuration (Forge 1.20.1 `v2.2.2`)

`config/rpg_lore/client.toml`

### `[display]`

| Setting | Default | Description |
|---------|---------|-------------|
| `showLoreIdInTooltip` | `false` | Show internal `lore_id` in Lore Book item tooltips (for pack authors) |

### `[codex_display]`

| Setting | Default | Description |
|---------|---------|-------------|
| `showCollectionNotification` | `true` | Show an action-bar message when a book is absorbed into the Codex |
| `playCollectionSound` | `true` | Play a sound when a book is absorbed into the Codex (`1.2` pitch new / `0.8` pitch spare) |
| `rememberSearch` | `true` | Keep Codex search text when the screen is closed and reopened |
| `showUnreadMarkers` | `true` | Show the crimson wax-seal unread marker next to unread collected books |

## Supported Languages

60 locales including: English (`en_us`, `en_gb`), Chinese (Simplified & Traditional), Spanish, Hindi, Arabic, French, German, Italian, Portuguese, Dutch, Polish, Russian, Ukrainian, Swedish, Danish, Norwegian (`nb_no`, `nn_no`), Finnish, Czech, Slovak, Hungarian, Romanian, Bulgarian, Greek, Turkish, Croatian, Serbian, Slovenian, Macedonian, Albanian, Estonian, Latvian, Lithuanian, Icelandic, Maltese, Catalan, Galician, Basque, Irish, Welsh, Belarusian, Japanese, Korean, Indonesian, Vietnamese, Thai, Bengali, Tamil, Filipino, Afrikaans, Swahili, Hausa, Amharic, Yoruba, Oromo, Igbo, Zulu, Somali, and more.

## Development (Forge 1.20.1)

Build the mod and run tests:

```bash
./gradlew build                 # Full build and tests
./gradlew compileJava           # Compile only
./gradlew test                  # Run JUnit tests
./gradlew runGameTestServer     # Run Forge GameTests (Curios excluded)
./gradlew runData               # Run data generators (Curios excluded)
```

JUnit tests cover data parsing, text layout, parchment color contrast, and save format migration. Forge GameTests cover entity-drop conditions, Codex collection logic, spare-copy handling, and death/respawn scenarios. Both Curios exclusions are configured in `build.gradle` because Curios's SRG mixin refmap does not remap in the official-mappings dev runtime.

See [docs/INTERACTIVE_TEXT.md](docs/INTERACTIVE_TEXT.md) for creating interactive click events and hover tooltips in lore books, and [docs/SAVE_FORMAT.md](docs/SAVE_FORMAT.md) for the Codex save file structure.

## Building from Source

```bash
git clone https://github.com/otectus/RPGLore.git
cd RPGLore
./gradlew build
```

The compiled JAR will be in `build/libs/`.

> **Note:** Gradle itself must run on JDK 17 -- newer JDKs are not supported
> by this Gradle/ForgeGradle version. If your system default is newer, point
> Gradle at a JDK 17 install, e.g. in `~/.gradle/gradle.properties`:
> `org.gradle.java.home=/path/to/jdk-17`

### Dev Runs

```bash
./gradlew runClient    # Launch a dev client
./gradlew runServer    # Launch a dev server
```

## Contributing

Contributions are welcome! Feel free to open issues or submit pull requests.

## License

[MIT](LICENSE)
