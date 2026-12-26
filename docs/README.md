# RPG Lore documentation

> **Platform & version parity (`v2.2.2`):** These guides cover **RPG Lore `2.2.2`** across both **NeoForge `1.21.1`** (`rpg_lore-neoforge-1.21.1-2.2.2.jar`, Java 21) and **Forge `1.20.1`** (`rpg_lore-2.2.2.jar`, Java 17). Both variants provide full 2.2.2 parity—including the Lore Codex browser overhaul, compact icon ribbons, datapack lore definitions, multi-route acquisition, interactive text, optional Curios integration, lectern/bookshelf support, `/rpglore validate`, and the public Java API. Platform-specific paths, tags, and API differences (such as DataComponents vs. NBT and NeoForge `1.0.0` upgrades) are noted where relevant.

## For players

Read these roughly in order the first time; each guide stands on its own afterwards.

| Page | What it covers |
|---|---|
| [Getting started](GETTING_STARTED.md) | Installing on NeoForge `1.21.1` (`2.2.2`) and Forge `1.20.1` (`2.2.2`), requirements, controls, and your first 10 minutes |
| [Lore books and reading](LORE_BOOKS_AND_READING.md) | Reading books, the auto-generated title page, interactive text, lecterns, bookshelves, and where books are found |
| [The Lore Codex](LORE_CODEX.md) | Soul-bound storage, duplicate banking, spare extraction, search, icon ribbon filters, keyboard navigation, and tooltips |
| [FAQ and troubleshooting](FAQ.md) | Common player and pack-maker questions, upgrading from NeoForge `1.0.0`, troubleshooting drops and Codex state, and bug-report checklist |

## For server owners and pack makers

| Page | What it covers |
|---|---|
| [Commands](COMMANDS.md) | Every `/rpglore` command, permission level, reload layer behavior, validation output, and Codex admin subcommand |
| [Configuration](CONFIGURATION.md) | Complete reference for `server.toml` and `client.toml`, `defaultconfigs`, drop balancing, and reload behavior |
| [Pack authors](PACK_AUTHORS.md) | Config vs. datapack layering (`pack_format` `48` / `15`), complete JSON book schema, entity/loot-table/advancement rules, and validation |
| [Interactive text](INTERACTIVE_TEXT.md) | Vanilla JSON text components inside pages, hover tooltips, click actions, `run_command` gating, and title/content layout |
| [Compatibility](COMPATIBILITY.md) | Curios API (`9.x` / `5.x`) slot integration, lectern/bookshelf behavior, multiplayer protocol sync, NeoForge `1.0.0` upgrade guide, and the Java acquisition API |

## Technical reference

| Page | What it covers |
|---|---|
| [Save format](SAVE_FORMAT.md) | World `SavedData` schemas (`rpg_lore_codex.dat` and `rpg_lore_tracking.dat`), NeoForge `1.21.1` DataComponents (`rpg_lore:lore_meta`, `rpg_lore:codex_summary`), Forge `1.20.1` item NBT, and migrations |
| [Interactive text example](examples/interactive_text_example.json) | Ready-to-test JSON book demonstrating hover tooltips, click events, and long title wrapping |
