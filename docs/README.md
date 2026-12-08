# RPG Lore documentation

## For players

Read these roughly in order the first time; each guide stands on its own afterwards.

| Page | What it covers |
|---|---|
| [Getting started](GETTING_STARTED.md) | Installing, requirements, controls, and your first 10 minutes with lore books and the Codex |
| [Lore books and reading](LORE_BOOKS_AND_READING.md) | Reading books, the auto-generated title page, interactive text, lecterns, bookshelves, and where books are found |
| [The Lore Codex](LORE_CODEX.md) | Soul-bound storage, duplicate banking, spare extraction, search, ribbon filters, keyboard navigation, and tooltips |
| [FAQ and troubleshooting](FAQ.md) | Common player and pack-maker questions, troubleshooting drops and Codex state, and bug-report checklist |

## For server owners and pack makers

| Page | What it covers |
|---|---|
| [Commands](COMMANDS.md) | Every `/rpglore` command, permission level, validation output, and Codex admin subcommand |
| [Configuration](CONFIGURATION.md) | Complete reference for `rpg_lore/server.toml` and `rpg_lore/client.toml`, locations, and reload behavior |
| [Pack authors](PACK_AUTHORS.md) | Config vs. datapack layering, complete JSON book schema, entity/loot-table/advancement rules, and validation |
| [Interactive text](INTERACTIVE_TEXT.md) | Vanilla JSON text components inside pages, hover tooltips, click actions, `run_command` gating, and title scaling |
| [Compatibility](COMPATIBILITY.md) | Curios API slot integration, multiplayer protocol sync, existing worlds, and the Java acquisition API |

## Technical reference

| Page | What it covers |
|---|---|
| [Save format](SAVE_FORMAT.md) | World `SavedData` NBT schemas (`rpg_lore_codex.dat` and `rpg_lore_tracking.dat`), item NBT keys, and v1 migration |
| [Interactive text example](examples/interactive_text_example.json) | Ready-to-test JSON book demonstrating hover tooltips, click events, and long title wrapping |
