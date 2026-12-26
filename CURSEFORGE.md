Data-driven lore books discovered through mob drops, loot tables, and advancements—collect them all in the Lore Codex.

> **Version & Platform Parity (`2.2.2`):**
> - **NeoForge 1.21.1 (`2.2.2`, `rpg_lore-neoforge-1.21.1-2.2.2.jar`):** Full feature parity with Forge 1.20.1 `2.2.2`—including the Lore Codex browser overhaul, compact icon-only ribbon tabs, datapack lore definitions, loot-table and advancement acquisition, interactive page text, Curios 9.x slot support, `/rpglore validate`, public Java API, and seamless upgrades from NeoForge `1.0.0`.
> - **Forge 1.20.1 (`2.2.2`, `rpg_lore-2.2.2.jar`):** Companion 1.20.1 release with identical gameplay, Codex browser, datapack loading, acquisition rules, interactive reader, and Curios 5.x support.

## Overview

RPG Lore lets pack makers and server owners define custom lore books entirely through JSON files or datapacks—no coding required. Books enter the world through mob drops, loot tables, and advancements, and players collect and browse them in the soul-bound **Lore Codex**.

## Features (`2.2.2`)

**JSON-Defined Lore Books & Datapacks**
- Add, edit, or remove books without recompiling; place top-level `.json` files in `config/rpg_lore/books/` or ship books in datapacks at `data/<namespace>/rpg_lore/books/<path>.json` (subfolders supported in datapacks).
- Customize title, author, page content, colors, enchantment glint, category, series, discovery hints, and searchable tags per book.
- Config definitions override datapack definitions with the same ID (logged at `INFO` level).

**Multiple Acquisition Routes**
- **Entity drops (`entity_drop` / `drop_conditions`):** Mobs drop books based on entity type, entity tags, biome, biome tags, dimension, time of day, weather, Y-level, player kills, and per-player copy caps.
- **Loot-table injection (`loot_table`):** Insert books into named non-entity loot tables (chests, fishing, gameplay tables) with configurable chance and weight (at most one lore book per table generation).
- **Advancements (`advancement`):** Grant books when players earn listed advancements—directly to the Codex (`codex`) or as a one-time physical copy (`inventory`).
- Rules are additive—the same book can acquire through any or all methods.

**Lore Codex Browser**
- Collect non-excluded books directly into the soul-bound Codex item on pickup; duplicate pickups are banked as extractable spare copies (capped at 99 per book) or left on the ground via the top-right Duplicates toggle.
- **Compact crimson icon-only ribbon tabs** along the book's right edge for **Category** (tag icon), **Filter** (funnel icon: All, Collected, Unread, Favorites, Missing), and **Sort** (bars + arrow icon: Default, Title, Category, Recent), with woven gold active highlights, smooth hover slide, and left-click / right-click / Shift+click cycling.
- **Framed live search bar** with a clickable clear (`×`) button searching across titles, authors, categories, and tags.
- **Crimson wax-seal unread markers**, **antique padlock icons** on uncollected entries, **persistent favorite stars**, and automatic parchment contrast clamping (`CodexColorUtil`) so bright custom colors stay crisp on parchment.
- **8 entries per page**, keyboard navigation (`Ctrl+F`, arrow keys, `Enter`, `Esc`), and remembered browsing state when returning from reading a book.
- Optional **Open Lore Codex** keybind (unbound by default) opens your Codex from inventory or a Curios slot.

**Custom Book Reader & Furniture**
- Auto-generated **title page** inside an ornamental bookplate frame with gold-accented corner brackets, bold auto-scaled title (up to 2 lines), diamond fleuron divider, and centered regular-weight author in parchment-contrasted ink.
- Content pages feature an editorial hairline, custom dark-ink page arrows, adaptive line spacing, and link hover highlights. Long titles (>32 characters) persist and read cleanly.
- **Interactive text:** Hover tooltips (`show_text`) and click events (`suggest_command`, `copy_to_clipboard`, `open_url`, `change_page` with target page preview) work in page text; `run_command` is off by default and gated by `reader.allowRunCommandClicks = true` (`open_file` is always blocked).
- **Lecterns & Chiseled Bookshelves:** Place Lore Books or the Lore Codex on vanilla Lecterns or store them in Chiseled Bookshelves.

**Optional Curios API Support**
- Equip the Lore Codex in a dedicated **`Codex`** Curios slot (soft dependency; RPG Lore works without Curios installed).

**In-Game Commands**
- `/rpglore reload` — reload `config/rpg_lore/books/` and merge onto the active datapack layer (use `/reload` to rescan datapack books).
- `/rpglore validate [book_id]` — inspect validation diagnostics captured from both layers without reloading.
- `/rpglore give <targets> <book_id> [track]` — give physical Lore Books to players.
- `/rpglore list` — list all loaded books with categories.
- `/rpglore collection` — view your own collection (no OP required).
- `/rpglore codex give|status|add|remove|reset` — operator Codex management.

**Localization**
- Fully localized into **60 languages** across item names, Codex controls, ribbon tooltips, Curios slot labels, keybinds, and commands.

## Requirements

- **NeoForge 1.21.1 (`2.2.2`):** Minecraft `1.21.1`, NeoForge `21.1.0+` (`[21.1.0,21.2)`), Java `21`, installed on both client and server (network protocol `3`). Optional: **Curios API** `[9.0,)` (`9.5.1+1.21.1` on NeoForge `<21.1.265`; `9.6.1+1.21.1` on NeoForge `21.1.265+`) for the dedicated Codex slot.
- **Forge 1.20.1 (`2.2.2`):** Minecraft `1.20.1`, Forge `47.3.0+` (`[47,)`), Java `17`, installed on both client and server (network protocol `3`). Optional: **Curios API** `5.4.7+` (`[5,)`) for the dedicated Codex slot.

## Upgrading from NeoForge `1.0.0`

Upgrading an existing NeoForge `1.21.1` world from `1.0.0` to `2.2.2` preserves existing physical Lore Books (`rpg_lore:lore_meta` DataComponent), existing `config/rpg_lore/books/*.json` definitions, and existing config values. Players receive a Lore Codex automatically on their next login when `codex.grantOnFirstJoin = true`. Update both client and server together (protocol `3`).

## Getting Started

1. Install the mod in your `mods/` folder (on both client and server for multiplayer).
2. Start your world or server once. RPG Lore creates:
   - `config/rpg_lore/server.toml` (NeoForge `1.21.1` dedicated servers) or `<world>/serverconfig/rpg_lore/server.toml` (singleplayer / Forge `1.20.1`) — server settings (copy to `defaultconfigs/rpg_lore/server.toml` for new-world defaults)
   - `config/rpg_lore/client.toml` — client display settings
   - `config/rpg_lore/books/` — folder for custom `.json` lore book definitions with a starter example (`the_fallen_kingdom.json`) and `_README.txt`
3. Add your own `.json` files to `config/rpg_lore/books/` or ship books in datapacks at `data/<namespace>/rpg_lore/books/<path>.json`.
4. Run `/rpglore reload` after editing config books (or `/reload` after editing datapack books), and use `/rpglore validate [book_id]` to inspect diagnostics.
5. Players receive a Lore Codex on first join (configurable). Right-click to browse your library.

## Links

- **Documentation:** https://github.com/otectus/RPGLore/tree/main/docs
- **GitHub:** https://github.com/otectus/RPGLore
- **Issue Tracker:** https://github.com/otectus/RPGLore/issues

## License

MIT
