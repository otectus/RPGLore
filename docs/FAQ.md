# FAQ and troubleshooting

## General, platforms, and starter content

**I installed RPG Lore and only see one book (*The Fallen Kingdom*). Is that normal?**
Yes. RPG Lore is a data-driven framework mod. On first launch it generates a single starter example (`config/rpg_lore/books/the_fallen_kingdom.json`) and `_README.txt`. Additional books come from your modpack, datapacks, or JSON files you place in `config/rpg_lore/books/`.

**I deleted `the_fallen_kingdom.json` and now I want it back (or want to make sure it stays deleted).**
RPG Lore only generates `the_fallen_kingdom.json` when the `config/rpg_lore/books/` folder does not exist yet. Deleting the example book keeps it deleted across restarts. To regenerate it, temporarily delete or rename the empty `config/rpg_lore/books/` folder and restart the world (or recreate the file manually).

**Does RPG Lore support both Forge 1.20.1 and NeoForge 1.21.1?**
Yes! **RPG Lore `2.2.2`** ships at full feature parity on both:
- **NeoForge `1.21.1`** (`rpg_lore-neoforge-1.21.1-2.2.2.jar`, NeoForge `[21.1.0,21.2)`, Java `21`, optional Curios `[9.0,)`)
- **Forge `1.20.1`** (`rpg_lore-2.2.2.jar`, Forge `[47,)`, Java `17`, optional Curios `[5,)`)

Fabric is not supported.

**Can I upgrade an existing NeoForge 1.21.1 `1.0.0` world to `2.2.2`?**
Yes. Back up your world first, replace `rpg_lore-1.0.0_1.21.1-neoforge.jar` with `rpg_lore-neoforge-1.21.1-2.2.2.jar` on both client and server (protocol `3`), and start normally. Existing physical Lore Books keep their `rpg_lore:lore_meta` component data, existing `config/rpg_lore/books/*.json` books and `server.toml` / `client.toml` settings remain valid, and players receive a Lore Codex on their next login when `codex.grantOnFirstJoin = true`.

**Curios fails to launch with "Mod curios requires neoforge 21.1.265 or above".**
`curios-neoforge-9.6.1+1.21.1` requires NeoForge `21.1.265+`. Either update NeoForge to `21.1.265+` (recommended) or use `curios-neoforge-9.5.1+1.21.1` if your server/pack is pinned to an earlier NeoForge `21.1.x` version (such as `21.1.250`).

## The Lore Codex

**I didn't receive a Lore Codex when joining the world.**
Check `server.toml` (`config/rpg_lore/server.toml` on NeoForge `1.21.1` dedicated servers, or `<world>/serverconfig/rpg_lore/server.toml` in singleplayer / Forge `1.20.1`) to make sure `codex.enabled = true` and `codex.grantOnFirstJoin = true`. Also note that the first-join grant only triggers once per world per player (`has_codex` flag in save data)—even after `/rpglore codex reset`. An operator can give you one with `/rpglore codex give <player>`.

**Why does pressing the "Open Lore Codex" keybind do nothing or say I don't have a Codex?**
- The keybind (`Open Lore Codex` under **RPG Lore** in Controls) is **unbound by default**—assign a key first.
- You must actually be carrying a Lore Codex in your **inventory** or **Curios `Codex` slot**. A Codex stored in a chest, lectern, or chiseled bookshelf does not count, and the keybind does nothing while another GUI screen is open.

**Why can't I extract a physical copy from the Codex?**
- The copy icon is greyed out when you have **0 banked spare copies** (`No spare copies`). You can never extract your permanent master entry; absorb at least one duplicate first.
- Extraction is also blocked if `codex.allowCopy = false` on the server, or if your inventory has **no free slot** (`Your inventory is full. Make room before copying.`).

**Why are duplicate Lore Books staying on the ground instead of going into my Codex?**
You toggled the **Duplicates** mode button (next to the search box) to **Left on the ground** (single book with red cross). Click it again to switch back to **Stored as spare copies** (stacked books with green check).

**Why do uncollected entries show `???`, and why doesn't search find them?**
By default `codex.revealUncollectedNames = false`, so the server redacts uncollected titles and tags before sending the catalog to your client. This prevents spoilers and stops search queries from leaking hidden book names.

**I added a book and it drops in-game, so why isn't it listed in the Codex?**
Check whether `"codex_exclude": true` is set in the book's JSON. Excluded books never enter the Codex and always go straight into your inventory on pickup.

## Drops, chests, and advancements

**Mobs aren't dropping any lore books.**
Check these in order:
1. Are books actually loaded? Run `/rpglore list` or `/rpglore validate`.
2. Is `acquisition.enableEntityDrops = true` in `server.toml`?
3. Did a **player** kill a **hostile** mob (`MobCategory.MONSTER`)? By default `drops.onlyHostileMobs = true`, `drops.allowNonPlayerKills = false`, and `require_player_kill = true` per rule.
4. Is the drop chance simply low? Default `drops.globalDropChance` is `0.05` (5%).
5. Did you already hit `max_copies_per_player` for that book? Remember `/rpglore give <player> <book> true` also counts toward that limit.

**I gave a book a `loot_table` or `advancement` rule, so why is it STILL dropping from zombies?**
For backward compatibility, if a book defines **neither** `drop_conditions` **nor** any `"type": "entity_drop"` entry inside its `"acquisition"` array, the parser automatically adds a default `entity_drop` rule! To make a chest-only or advancement-only book that never drops from mobs, include an explicit `"entity_drop"` entry with `"base_chance": 0.0` (or `"chance": 0.0`):

```json
"acquisition": [
  { "type": "entity_drop", "base_chance": 0.0 },
  { "type": "loot_table", "loot_tables": ["minecraft:chests/simple_dungeon"], "chance": 0.4 }
]
```

**I revoked an advancement with `/advancement revoke`, re-earned it, and didn't get another physical book.**
Advancement rules with `"delivery": "inventory"` deliberately enforce a per-player limit of `1` so revoking and re-granting an advancement cannot duplicate physical books.

**I added `max_copies_per_player` on a book with a `loot_table` rule, but chests still spawn extra copies.**
Per-player copy caps (`max_copies_per_player`) apply to `entity_drop` rules (and `inventory` advancement grants, capped at 1). Chest/loot-table generation has no guaranteed target player at generation time and does not enforce `max_copies_per_player`.

## Book authoring, reloading, and interactive text

**I put JSON files in a subfolder like `config/rpg_lore/books/chapter1/book.json`, and they aren't loading.**
The config folder (`config/rpg_lore/books/`) scans top-level `.json` files only; subfolders are ignored there. If you want nested folder paths (such as `my_pack:chapter1/book`), put them in a **datapack** under `data/<namespace>/rpg_lore/books/<path>.json` instead.

**I edited a book file and ran `/reload` (or `/rpglore reload`), why didn't my changes apply?**
Each command refreshes its own layer:
- **`/rpglore reload`** rescans **only** `config/rpg_lore/books/` and merges it onto the active datapack layer.
- **`/reload`** rescans **only** datapack books (`data/<namespace>/rpg_lore/books/*.json`) and re-merges them with the already-loaded config layer (it does **not** re-read `config/rpg_lore/books/` from disk).
If you edited both config files and datapack files, run both `/reload` and `/rpglore reload`.

**Why didn't `/rpglore validate` pick up the new JSON file I just saved?**
`/rpglore validate` reports the diagnostics captured during the **most recent load or reload** without scanning disk again. Run `/rpglore reload` (for config books) or `/reload` (for datapack books) first, then run `/rpglore validate [book_id]`.

**My `run_command` click event in a lore book does nothing when clicked.**
For security against untrusted third-party packs, `run_command` clicks are blocked by default. Server owners must set `reader.allowRunCommandClicks = true` in `server.toml` (with `codex.enabled = true` so the Codex player-state packet syncs the flag to clients). Note that `open_file` is always blocked regardless of config.

**My `change_page` link jumped to the wrong page!**
`change_page` uses **1-based content page numbers** and does **not** count the auto-generated title page. `"value": "1"` jumps to the first content page; `"0"` or negative values jump to the title page (page `0`).

**How do long book titles (>32 characters) behave on Lecterns?**
- On **NeoForge `1.21.1` (`2.2.2`)**, `WrittenBookContent.title` is safely bounded to 32 characters while the full title is preserved in `rpg_lore:lore_meta`, so >32-character lore books read cleanly both in RPG Lore's custom screen and on vanilla Lecterns.
- On **Forge `1.20.1` (`2.2.2`)**, reading from your hand or the Lore Codex bypasses vanilla's 32-character title limit, while vanilla's Lectern book screen still enforces vanilla's 32-character limit.

**My book failed to load with an invalid JSON error around quotes in `pages`.**
Inside string-encoded JSON text components in `"pages"`, inner double quotes must be escaped as `\"` (for example `"{\"text\":\"Hello\"}"`), or you can write the page directly as an unquoted JSON object `{ "text": "Hello" }`. Run `/rpglore reload` followed by `/rpglore validate <book_id>` to see the exact line, column, JSON path, and fix suggestion.

## Reporting a problem

When opening an issue on [GitHub](https://github.com/otectus/RPGLore/issues), please include:

1. Minecraft, NeoForge/Forge, RPG Lore, and (if installed) Curios versions.
2. Output of `/rpglore validate` (for book authoring issues) or `/rpglore codex status <player>` (for Codex issues).
3. Your `logs/latest.log` (showing reload/override messages and any errors).
4. The relevant book `.json` file and `server.toml` / `client.toml` if reproducible with a specific config.
