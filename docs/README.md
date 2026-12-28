# RPG Lore documentation

> **Platform & version scope:** These guides document the current **Forge `1.20.1` (`v2.2.2`, `rpg_lore-2.2.2.jar`)** release, which includes the full 2.x Lore Codex browser, datapack lore definitions, multi-route acquisition, interactive text, Curios integration, and public Java API. CurseForge also hosts a legacy **`1.0.0`** initial release (`rpg_lore-1.0.0_1.21.1-neoforge.jar`) for **NeoForge `1.21.1`** (basic config-folder JSON books and mob drops) that does **not** include 2.x Codex, datapack, or UI parity.

## For players

Read these roughly in order the first time; each guide stands on its own afterwards.

| Page | What it covers |
|---|---|
| [Getting started](GETTING_STARTED.md) | Installing on Forge `1.20.1` (`2.2.2`) vs. legacy NeoForge `1.21.1` (`1.0.0`), requirements, controls, and your first 10 minutes |
| [Lore books and reading](LORE_BOOKS_AND_READING.md) | Reading books, the auto-generated title page, interactive text, lecterns, bookshelves, and where books are found |
| [The Lore Codex](LORE_CODEX.md) | *(Forge 1.20.1 `2.2.2`)* Soul-bound storage, duplicate banking, spare extraction, search, icon ribbon filters, keyboard navigation, and tooltips |
| [FAQ and troubleshooting](FAQ.md) | Common player and pack-maker questions, platform differences, troubleshooting drops and Codex state, and bug-report checklist |

## For server owners and pack makers

| Page | What it covers |
|---|---|
| [Commands](COMMANDS.md) | Every `/rpglore` command, permission level, reload layer behavior, validation output, and Codex admin subcommand |
| [Configuration](CONFIGURATION.md) | Complete reference for `<world>/serverconfig/rpg_lore/server.toml` and `config/rpg_lore/client.toml`, `defaultconfigs`, and reload behavior |
| [Pack authors](PACK_AUTHORS.md) | Config vs. datapack layering, complete JSON book schema, entity/loot-table/advancement rules, and validation |
| [Interactive text](INTERACTIVE_TEXT.md) | Vanilla JSON text components inside pages, hover tooltips, click actions, `run_command` gating, and title/content layout |
| [Compatibility](COMPATIBILITY.md) | Curios API slot integration, lectern/bookshelf behavior, multiplayer protocol sync, existing worlds, and the Java acquisition API |

## Technical reference

| Page | What it covers |
|---|---|
| [Save format](SAVE_FORMAT.md) | *(Forge 1.20.1 `2.2.2`)* World `SavedData` NBT schemas (`rpg_lore_codex.dat` and `rpg_lore_tracking.dat`), item NBT keys, and v1 migration |
| [Interactive text example](examples/interactive_text_example.json) | Ready-to-test JSON book demonstrating hover tooltips, click events, and long title wrapping |
