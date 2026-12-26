# Configuration

RPG Lore uses two TOML configuration files plus a JSON books directory. All configuration sections, key names, ranges, and defaults are identical across **NeoForge `1.21.1` (`v2.2.2`)** and **Forge `1.20.1` (`v2.2.2`)**.

| File | Location | Scope | Changes take effect |
|---|---|---|---|
| Server config | `config/rpg_lore/server.toml` *(NeoForge `1.21.1` dedicated servers)* or `<world>/serverconfig/rpg_lore/server.toml` *(singleplayer & Forge `1.20.1`)* | Drops, acquisition sources, Codex rules, click-command safety | While the world runs (server-authoritative in multiplayer) |
| Client config | `config/rpg_lore/client.toml` | Tooltip IDs, collection feedback, Codex search/unread display | Immediately |
| Config book definitions | `config/rpg_lore/books/*.json` | Custom book content and acquisition rules (overrides datapacks) | On world start or `/rpglore reload` |
| Datapack book definitions | `data/<namespace>/rpg_lore/books/<path>.json` | Pack-distributed lore books (subfolders supported) | On world start or `/reload` |

> [!TIP]
> For per-world `SERVER` configs (singleplayer on NeoForge `1.21.1` and all setups on Forge `1.20.1`), place a copy at `defaultconfigs/rpg_lore/server.toml` in your instance root to apply the same defaults to every newly created world. On NeoForge `1.21.1` dedicated servers, NeoForge reads and writes `config/rpg_lore/server.toml` directly.

> [!NOTE]
> **Upgrading from NeoForge `1.0.0`:** Existing `[drops]` and `[display]` settings in `server.toml` and `client.toml` are preserved automatically; the new `[acquisition]`, `[codex]`, `[reader]`, and `[codex_display]` sections are appended with their default values on first launch.

## Server configuration (`v2.2.2`)

File path: `config/rpg_lore/server.toml` (NeoForge `1.21.1` dedicated servers) or `<world>/serverconfig/rpg_lore/server.toml` (singleplayer / Forge `1.20.1`).

### `[drops]`

Controls global mob-drop behavior for `entity_drop` and legacy `drop_conditions` rules.

| Key | Type | Default | Range | Effect |
|---|---|---|---|---|
| `globalDropChance` | double | `0.05` | `0.0` – `1.0` | Base chance (5% by default) for a mob kill to drop from matching books that do not specify their own `base_chance` / `chance` override |
| `onlyHostileMobs` | boolean | `true` | `true` / `false` | When `true`, only hostile mobs (`MobCategory.MONSTER`) can trigger book drops |
| `maxBooksPerKill` | int | `1` | `1` – `10` | Maximum number of different lore books that can drop from a single kill across both override and global-pool books |
| `enablePerBookWeights` | boolean | `true` | `true` / `false` | When `true`, uses each book's `weight` for weighted drop selection (and scales `loot_table` weights). When `false`, all candidates have equal weight |
| `lootScaling` | boolean | `false` | `true` / `false` | When `true`, each level of the Looting enchantment on the killing tool (from `LootContextParams.TOOL`, falling back to main hand) adds `+0.01` (`+1%`) to `globalDropChance` (does not alter explicit per-book `base_chance` / `chance` overrides) |
| `allowNonPlayerKills` | boolean | `false` | `true` / `false` | When `true`, non-player kills (wolves, iron golems, traps, etc.) can trigger drops for rules that also set `require_player_kill: false` |

### `[acquisition]`

Global master switches for each of the three acquisition routes.

| Key | Type | Default | Effect |
|---|---|---|---|
| `enableEntityDrops` | boolean | `true` | Allows books with `entity_drop` / `drop_conditions` rules to drop from mob kills |
| `enableLootTables` | boolean | `true` | Allows books with `loot_table` rules to inject into named non-entity chest, fishing, and gameplay loot tables |
| `enableAdvancements` | boolean | `true` | Allows books with `advancement` rules to be granted when a player earns a listed advancement |

### `[codex]`

Controls the Lore Codex item, auto-collection, duplicate handling, and catalog visibility.

| Key | Type | Default | Effect |
|---|---|---|---|
| `enabled` | boolean | `true` | Enables or disables the Lore Codex system (hides the Codex from creative tabs, blocks opening, disables auto-collect and `LoreAcquisitionService.collect`) |
| `soulbound` | boolean | `true` | Keeps the Codex through death (stashing from inventory or Curios slots and restoring on respawn or next login when `keepInventory` is false) and cancels accidental `Q` drops |
| `autoCollect` | boolean | `true` | Picking up a non-excluded Lore Book while carrying a Codex absorbs it directly into the Codex instead of your inventory |
| `grantOnFirstJoin` | boolean | `true` | Automatically grants players a Lore Codex on their first login to the world |
| `allowCopy` | boolean | `true` | Allows players to extract banked spare copies from the Codex into their inventory |
| `allowDuplicatePrevention` | boolean | `true` | Shows and enables the Duplicates mode toggle in the Codex UI (absorb spares vs. leave duplicates on the ground) |
| `revealUncollectedNames` | boolean | `false` | When `true`, shows uncollected book titles in the Codex. When `false`, uncollected titles are redacted on the wire and displayed as `???` |
| `enableDiscoveryHints` | boolean | `true` | Shows a book's `discovery_hint` on uncollected entries in the Codex tooltip |

### `[reader]`

| Key | Type | Default | Effect |
|---|---|---|---|
| `allowRunCommandClicks` | boolean | `false` | Allows `run_command` click events inside lore book pages. Off by default because lore packs may be third-party content; `open_file` is always blocked regardless of config. Note: this setting is synced via the Codex player-state packet, so `codex.enabled` must also be `true` for clients to receive `true`. |

## Client configuration (`v2.2.2`)

File path: `config/rpg_lore/client.toml`

### `[display]`

| Key | Type | Default | Effect |
|---|---|---|---|
| `showLoreIdInTooltip` | boolean | `false` | Appends the internal `lore_id` (e.g., `rpg_lore:the_fallen_kingdom`) to Lore Book item tooltips—useful while authoring packs |

### `[codex_display]`

| Key | Type | Default | Effect |
|---|---|---|---|
| `showCollectionNotification` | boolean | `true` | Shows the hotbar action-bar message (`New entry: ...` or `Spare copy stored: ...`) when absorbing a Lore Book |
| `playCollectionSound` | boolean | `true` | Plays an enchantment sound when absorbing a Lore Book (`1.2` pitch for new entries, `0.8` pitch for spares) |
| `rememberSearch` | boolean | `true` | Keeps typed search text when closing and reopening the Codex screen (category, filter, sort, and page are always preserved) |
| `showUnreadMarkers` | boolean | `true` | Displays the crimson wax-seal unread marker next to collected books that have not been opened yet |

## Default generated files

On first startup when `config/rpg_lore/books/` does not exist yet, RPG Lore creates:

- `config/rpg_lore/books/the_fallen_kingdom.json` — starter example book (only generated when the folder itself is newly created; deleting it keeps it deleted).
- `config/rpg_lore/books/_README.txt` — plain-text field reference (automatically refreshed when RPG Lore's internal documentation version increments; currently v3).
