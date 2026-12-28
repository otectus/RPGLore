# Pack authors

RPG Lore loads every lore book from JSON files—no Java code required. On **Forge `1.20.1` (`v2.2.2`)**, pack makers can ship books inside **datapacks**, configure overrides in **`config/rpg_lore/books/`**, combine mob/boss drops, chest loot tables, and advancements on a single book, and inspect validation diagnostics in-game with `/rpglore validate`.

> [!NOTE]
> **Platform scope:** Datapack loading, `format_version`, the `acquisition` array (`entity_drop`, `loot_table`, `advancement`), Codex metadata (`category`, `tags`, `discovery_hint`, `series`, `series_order`, `codex_exclude`, `show_glint`), and `/rpglore validate` are **Forge `1.20.1` (`v2.2.2`)** features. The legacy **NeoForge `1.21.1` (`1.0.0`)** CurseForge build only supports basic config-folder JSON books with `drop_conditions`.

## Loading layers and precedence

RPG Lore merges two definition layers at runtime:

| Layer | Location | Subfolders | Default book ID | Reloaded by |
|---|---|---|---|---|
| **Datapack** (base) | `data/<namespace>/rpg_lore/books/<path>.json` | Supported (`history/fall.json` -> `<namespace>:history/fall`) | `<namespace>:<path>` | `/reload` (or world start) |
| **Config** (override) | `config/rpg_lore/books/<filename>.json` | **Not scanned** (top-level `.json` files only) | `rpg_lore:<filename>` | `/rpglore reload` (or world start) |

- **Two independent reload triggers:** `/reload` rescans **only** the datapack layer from disk and re-merges it with the already-loaded config layer in memory. `/rpglore reload` rescans **only** `config/rpg_lore/books/` from disk and merges it onto the active datapack layer. If you edit both layers, run both `/reload` and `/rpglore reload`.
- **Explicit `id` field:** Any book JSON may declare `"id": "my_pack:custom_id"` to override the path-derived ID (must be a valid Minecraft `ResourceLocation`).
- **Config overrides datapack:** If a config file and a datapack file share the same ID, the config version always wins and an `INFO` message is logged so server owners can audit overrides.
- **Duplicates within one layer:** Sources in a layer are processed in alphabetical display-path order. The first valid source for an ID wins; later duplicates produce a warning and are skipped.
- **Datapack `pack_format`:** `15` for Minecraft `1.20.1`.

## Book JSON schema

Every `.json` file defines one JSON object. Unknown keys trigger a warning with `"Did you mean ...?"` suggestions (within edit distance `2`)—except keys starting with `_` (such as `"_comment"`) or containing `:` which are silently ignored as extension namespaces.

### Core and metadata fields

| Field | Type | Required | Default | Notes |
|---|---|---|---|---|
| `format_version` | int | No | `1` | Only version `1` is supported; any other value fails to load |
| `id` | string | No | *(derived)* | Explicit `ResourceLocation` ID (e.g., `"my_pack:ancient_edict"`) |
| `title` | string | **Yes** | — | Displayed on item name, Codex, and title page. Non-empty; titles over `48` chars produce a warning (still loaded; long titles >32 chars work properly in RPG Lore's reader) |
| `pages` | array | **Yes** | — | Non-empty array of plain strings, inline JSON text component objects, or serialized JSON component strings. Capped at `200` pages with a warning. See [Interactive text](INTERACTIVE_TEXT.md) |
| `author` | string | No | `"Unknown"` | Displayed on title page and tooltips |
| `generation` | int | No | `0` | `0` = Original, `1` = Copy, `2` = Copy of Copy, `3` = Tattered. Clamped to `0..3` with warning |
| `weight` | number | No | `1.0` | Selection weight when competing with other books. Clamped to minimum `0.01` with warning if `<= 0` |
| `category` | string | No | *(none)* | Groups books under the Codex **Category** ribbon and `/rpglore list` |
| `tags` | array of strings | No | `[]` | Searchable keywords for the Codex search bar; trimmed, blank/non-string entries dropped with warning |
| `discovery_hint` | string | No | *(none)* | Hint shown in tooltips for uncollected Codex entries when `codex.enableDiscoveryHints = true` |
| `series` | string | No | *(none)* | Series name shown in the Codex entry tooltip |
| `series_order` | int | No | `0` | Numeric position in the series; negative values clamp to `0` with warning |
| `codex_exclude` | boolean | No | `false` | When `true`, excludes this book from the Lore Codex; pickups go straight to inventory |

### Appearance fields (all optional)

| Field | Type | Default | Notes |
|---|---|---|---|
| `title_color` | string | `"FFFF55"` | 6-digit hex color (leading `#` optional). Used on item name (`#FFFF55` default), title page, and Codex row; clamped by `CodexColorUtil` into deep manuscript ink on parchment (omitted `title_color` uses dark ink `#21140C` in Codex rows) |
| `author_color` | string | `"AAAAAA"` / `"555555"` | 6-digit hex color (defaults to gray `#AAAAAA` in item tooltips and `#555555` raw default on the title page, clamped by `CodexColorUtil` to deep sepia `#261911` for parchment contrast) |
| `description` | string | *(none)* | Italic summary line shown in the item tooltip below `----------` |
| `description_color` | string | `"55FFFF"` | 6-digit hex color for `description` |
| `hide_generation` | boolean | `false` | Hides the `Original` / `Copy` generation label in the item tooltip |
| `show_glint` | boolean | `true` | Controls enchantment glint shimmer on the `Lore Book` item |

## Acquisition rules

Books can enter the world through three additive rule types inside an `"acquisition"` array (`entity_drop`, `loot_table`, `advancement`), plus legacy top-level `"drop_conditions"`.

> [!WARNING]
> **Important fallback rule for chest-only or advancement-only books:**
> If a book defines **neither** `"drop_conditions"` **nor** any `"type": "entity_drop"` rule inside `"acquisition"`, RPG Lore automatically adds a default `entity_drop` rule for backward compatibility—meaning mobs will still drop it at `globalDropChance`!
> To make a book obtainable **only** from chests or advancements (never from mob drops), explicitly add `{ "type": "entity_drop", "base_chance": 0.0 }` (or `"chance": 0.0`) inside `"acquisition"`.

### 1. Mob & boss drops (`entity_drop` / `drop_conditions`)

Each `"type": "entity_drop"` rule (or top-level `"drop_conditions"` object) accepts these filters. Omitted filters match everything:

| Field | Type | Default | Description |
|---|---|---|---|
| `mob_types` | array of IDs | *(any)* | Exact entity type IDs, e.g. `["minecraft:warden", "minecraft:wither"]` for boss drops or `["minecraft:zombie"]` |
| `mob_tags` | array of tags | *(any)* | Entity type tags without `#`, e.g. `["minecraft:undead"]` or modded boss tags such as `["forge:bosses"]` |
| `biomes` | array of IDs | *(any)* | Biome IDs at the kill location, e.g. `["minecraft:deep_dark"]` |
| `biome_tags` | array of tags | *(any)* | Biome tags without `#`, e.g. `["minecraft:is_overworld"]` |
| `dimensions` | array of IDs | *(any)* | Dimension IDs, e.g. `["minecraft:the_nether", "minecraft:the_end"]` |
| `min_y` / `max_y` | int | *(any)* | Inclusive Y-coordinate bounds at the victim's position (if `min_y > max_y`, values are swapped with a warning) |
| `time` | string | `"ANY"` | `"ANY"`, `"DAY_ONLY"`, or `"NIGHT_ONLY"` |
| `weather` | string | `"ANY"` | `"ANY"`, `"CLEAR_ONLY"`, `"RAIN_ONLY"`, or `"THUNDER_ONLY"` |
| `require_player_kill` | boolean | `true` | Requires a player killer (checked via `KILLER_ENTITY` and `LAST_DAMAGE_PLAYER`); note server `drops.allowNonPlayerKills` must also be `true` for non-player kills to fire |
| `base_chance` / `chance` | number | *(global)* | Per-book probability override (`0.0` – `1.0`). In `entity_drop`, `chance` is an alias for `base_chance` (if both appear, `chance` wins with a warning) |
| `max_copies_per_player` | int | `-1` | Max drops a single player can receive via mob drops (`-1` = unlimited; values `< -1` reset to `-1` with warning) |

**How drop rolls work:**
1. Global gates run first: `acquisition.enableEntityDrops`, `drops.allowNonPlayerKills`, and `drops.onlyHostileMobs`.
2. Books with an explicit `base_chance` / `chance` are evaluated first, independently rolling `random < base_chance`, up to `drops.maxBooksPerKill`. Setting `"base_chance": 0.0` never drops. (`drops.lootScaling` does not modify explicit `base_chance` / `chance` overrides.)
3. If `droppedCount < maxBooksPerKill` and books without `base_chance` match, the global pool rolls `globalDropChance` (`+0.01` per Looting level if `drops.lootScaling = true`), then samples without replacement up to the remaining `maxBooksPerKill` slots using `weight` (when `drops.enablePerBookWeights = true`).
4. A book with multiple `entity_drop` rules can drop at most once per kill (first matching rule wins).

### 2. Loot tables (`loot_table`)

Injects the book into chests, fishing tables, archaeology, or other non-entity loot tables. Entity death tables (`entities/*`) are deliberately skipped so mob drops stay with `entity_drop`.

| Field | Type | Required | Default | Description |
|---|---|---|---|---|
| `type` | string | **Yes** | — | Must be `"loot_table"` |
| `loot_tables` | array of IDs | **Yes** | — | Non-empty list of valid loot table `ResourceLocation` IDs, e.g. `["minecraft:chests/ancient_city", "minecraft:chests/stronghold_library"]` |
| `chance` | number | No | `1.0` | Probability (`0.0` – `1.0`) this rule enters the selection pool for that chest/table roll |
| `weight` | number | No | `1.0` | Rule selection weight (`> 0`; clamped to `0.01`). Effective weight is `rule.weight * (enablePerBookWeights ? book.weight : 1.0)` |

- At most **one** lore book is injected per loot-table generation (candidates that pass their `chance` roll compete by weight).
- `max_copies_per_player` does **not** apply to loot-table rules because chests may generate without a specific player.

### 3. Advancements (`advancement`)

Grants a book when a player earns any of the listed advancements.

| Field | Type | Required | Default | Description |
|---|---|---|---|---|
| `type` | string | **Yes** | — | Must be `"advancement"` |
| `advancements` | array of IDs | **Yes** | — | Non-empty list of valid advancement `ResourceLocation` IDs, e.g. `["minecraft:story/enter_the_end"]` |
| `delivery` | string | No | `"codex"` | `"codex"` collects the entry directly into the player's Codex (no-op if already collected); `"inventory"` gives a physical copy (once per player per book, even if the advancement is revoked and re-earned) |

## Complete copy-pasteable examples

### Example 1: Boss & mob drop with series and discovery hint

Save as `config/rpg_lore/books/warden_journal.json` (or `data/my_pack/rpg_lore/books/deep_dark/warden_journal.json`):

```json
{
  "format_version": 1,
  "title": "Echoes Beneath the Deep Slate",
  "author": "Surveyor Kael",
  "generation": 0,
  "weight": 2.0,
  "title_color": "2DD4BF",
  "author_color": "94A3B8",
  "description": "Field notes recovered from the deepest ruins.",
  "description_color": "67E8F9",
  "category": "Deep Dark",
  "series": "Sunken Archive",
  "series_order": 1,
  "tags": ["warden", "ancient city", "sculk"],
  "discovery_hint": "Slay the guardian of the Deep Dark.",
  "acquisition": [
    {
      "type": "entity_drop",
      "mob_types": ["minecraft:warden"],
      "dimensions": ["minecraft:overworld"],
      "max_y": 0,
      "require_player_kill": true,
      "chance": 0.75,
      "max_copies_per_player": 1
    }
  ],
  "pages": [
    "We counted three shriekers before the lanterns went cold.",
    {
      "text": "",
      "extra": [
        { "text": "Do not step off the wool. " },
        {
          "text": "[Inspector Note]",
          "color": "dark_aqua",
          "underlined": true,
          "hoverEvent": {
            "action": "show_text",
            "contents": { "text": "Recorded at Y = -51", "italic": true }
          }
        }
      ]
    }
  ]
}
```

### Example 2: Chest-only loot table book (no mob drops)

Notice the explicit `entity_drop` rule with `"chance": 0.0` so ordinary mobs never drop this chest book:

```json
{
  "format_version": 1,
  "title": "Quartermaster's Ledger",
  "author": "Fort Bastion",
  "category": "Ruins",
  "tags": ["dungeon", "bastion", "supply"],
  "discovery_hint": "Search forgotten dungeon or stronghold chests.",
  "acquisition": [
    {
      "type": "entity_drop",
      "chance": 0.0
    },
    {
      "type": "loot_table",
      "loot_tables": [
        "minecraft:chests/simple_dungeon",
        "minecraft:chests/stronghold_corridor"
      ],
      "chance": 0.35,
      "weight": 1.5
    }
  ],
  "pages": [
    "Inventory check: forty iron ingots, twelve bundles of arrows, and two crates of dried rations.",
    "Orders came at dusk to seal the lower corridor."
  ]
}
```

### Example 3: Advancement-rewarded book (Codex + chest fallback)

```json
{
  "format_version": 1,
  "title": "Notes Beyond the Void",
  "author": "Archivist Vesper",
  "title_color": "C084FC",
  "category": "The End",
  "series": "Sunken Archive",
  "series_order": 2,
  "discovery_hint": "Step through the End Portal or search an End City chest.",
  "acquisition": [
    {
      "type": "entity_drop",
      "chance": 0.0
    },
    {
      "type": "advancement",
      "advancements": ["minecraft:story/enter_the_end"],
      "delivery": "codex"
    },
    {
      "type": "loot_table",
      "loot_tables": ["minecraft:chests/end_city_treasure"],
      "chance": 0.25,
      "weight": 1.0
    }
  ],
  "pages": [
    "The sky here does not sleep; it simply waits.",
    "Chorus fruit tastes faintly of static and storm clouds."
  ]
}
```

### Example 4: Datapack structure and `pack.mcmeta`

```text
<world>/datapacks/my_lore_pack/
├── pack.mcmeta
└── data/
    └── my_lore_pack/
        └── rpg_lore/
            └── books/
                ├── history/
                │   └── crownfall.json      -> ID: my_lore_pack:history/crownfall
                └── bestiary/
                    └── drowned_tale.json   -> ID: my_lore_pack:bestiary/drowned_tale
```

`pack.mcmeta`:

```json
{
  "pack": {
    "pack_format": 15,
    "description": "Custom lore books for RPG Lore"
  }
}
```

### Resource pack customization

If you use `"translate"` components inside book pages, ship your translation keys in a standard resource pack (`assets/<namespace>/lang/en_us.json`, `pack_format: 15`). Pack makers can also override RPG Lore's custom textures via resource packs:

- `assets/rpg_lore/textures/gui/book.png` — custom Lore Book reader background and page arrows
- `assets/rpg_lore/textures/gui/codex.png` — custom Lore Codex GUI, ribbons, search icons, and row sprites
- `assets/rpg_lore/textures/item/lore_book.png` and `lore_codex.png` — item icons
- `assets/rpg_lore/textures/slot/empty_codex_slot.png` — 16×16 Curios empty-slot silhouette

## Validation and JSON diagnostics

- Config files are parsed strictly first (standard quoted keys, no comments, no trailing commas, no trailing content). If strict parsing fails, RPG Lore tries lenient JSON parsing and attaches a `WARNING` with line and column numbers.
- Apply edits first—`/rpglore reload` for config-folder edits or `/reload` for datapack edits—then run `/rpglore validate` to summarize every source across both layers, or `/rpglore validate <book_id>` to print a single book's exact line/column, JSON path, expected vs. actual types, and typo suggestions in chat.
