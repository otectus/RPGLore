# Lore books and reading

RPG Lore adds two items under the **Tools & Utilities** creative tab: the **Lore Book** (`rpg_lore:lore_book`) and the **Lore Codex** (`rpg_lore:lore_codex`). There are no crafting recipes, scrolls, or tablets—every lore entry in the game is a data-driven **Lore Book**.

## Item appearance and tooltips

A populated Lore Book item has custom styling driven by its JSON definition and stored DataComponents (NeoForge `1.21.1`) / NBT (Forge `1.20.1`):

![Item tooltip showing purple The Fallen Kingdom lore fragment flavor tag on an artifact](/screenshots/docs/rpg-lore/discoverable-lore-item-tooltip.webp "Hover over named artifacts and scraps to uncover hidden RPG Lore hints.")

- **Item name:** Bold colored book title (defaults to yellow `#FFFF55` when `title_color` is omitted).
- **Enchantment glint:** Enabled by default (`show_glint: true`). Blank template books obtained via `/give @s rpg_lore:lore_book` without lore metadata do not glint.
- **Author line:** Bold `By <author>` (defaults to gray `#AAAAAA` in the tooltip).
- **Generation label:** Shown in italics unless `hide_generation` is `true`:
  - `0` — *Original* (gold)
  - `1` — *Copy* (dark gray)
  - `2` — *Copy of Copy* (dark gray)
  - `3` — *Tattered* (dark gray)
- **Description:** If defined, shown below a `----------` divider in italics (defaults to aqua `#55FFFF`).
- **Internal Lore ID:** Hidden by default; pack makers can enable `display.showLoreIdInTooltip = true` in [Client configuration](CONFIGURATION.md#client-configuration) to inspect each book's `lore_id` directly in its tooltip.

## The custom book reader

Right-clicking a Lore Book in your hand—or opening it from the Lore Codex—launches RPG Lore's custom book screen (`textures/gui/book.png`), distinct from vanilla written books:

![Illustrated parchment pages open inside a discovered RPG Lore Codex chapter](/screenshots/docs/rpg-lore/lore-codex-entry-reader.webp "Flip through full multi-page lore entries recorded automatically upon discovery.")

- **Auto-generated title page (page 0):** Every Lore Book opens on a dedicated title page framed inside an **ornamental bookplate border with gold-accented corner brackets**, showing:
  - The bold title, centered and scaled (`1.5×` base, stepped from `1.0×` down to `0.75×` in `0.05` increments) across up to two lines, truncating with `...` only if needed, with colors clamped for parchment contrast (`CodexColorUtil.ensureParchmentContrast`).
  - A drawn **ornamental diamond fleuron divider**.
  - Regular-weight centered `By <author>` (raw default `#555555` clamped via `CodexColorUtil.ensureParchmentContrast` to deep sepia `#261911` on parchment), wrapped and ellipsized if too long to fit the page frame.
- **Long title safety:** On NeoForge `1.21.1`, `WrittenBookContent.title` is safely bounded to vanilla's 32-character codec limit while the full title is preserved in `rpg_lore:lore_meta`, so books with titles longer than 32 characters serialize, network-sync, open in `LoreBookScreen`, and even display on vanilla lecterns cleanly. On Forge `1.20.1`, RPG Lore's custom reader loads page lists directly from NBT so long titles stay readable in hand and in the Codex.
- **Content pages (page 1+):** Content pages begin immediately after the title page, with an editorial hairline below the page indicator (`Page X of Y` counting content pages only), custom dark-ink page arrows, parchment-contrast ink clamping (`CodexColorUtil.ensureParchmentContrast`), and adaptive line spacing (`11px` on short pages/TOCs down to `9px` on dense pages via `BookTextLayout.lineStep`). Hovering clickable links highlights the line subtly with a left accent bar, and hovering `change_page` links (without a custom `hoverEvent`) previews the target (`Page X of Y`) in gold.
- **Automatic read tracking:** Opening a physical Lore Book from your hand (or opening an entry from the Codex) automatically marks that entry as **Read** in your Lore Codex (if you have collected it and the Codex system is enabled).

## Interactive text while reading

Content pages support vanilla JSON text components, including hover notes and clickable actions (the title page itself has no clickable elements):

- **Hover tooltips (`show_text`):** Hovering over highlighted text displays extra notes or lore annotations.
- **Page links (`change_page`):** Clicking jumps directly to another content page in the book (1-based content page number, excluding the title page).
- **Command suggestions (`suggest_command`):** Pastes a command into your chat box without running it.
- **Clipboard (`copy_to_clipboard`):** Copies a string (such as a coordinate, seed, or book ID) to your clipboard.
- **Web links (`open_url`):** Prompts with Minecraft's standard URL confirmation screen before opening a link.
- **Running commands (`run_command`):** Blocked by default for server safety; only runs if the server operator sets `reader.allowRunCommandClicks = true` (and `codex.enabled = true` so the flag syncs to clients).
- **Opening local files (`open_file`):** Always blocked.

See [Interactive text](INTERACTIVE_TEXT.md) if you are authoring interactive pages.

## Lecterns and Chiseled Bookshelves

Lore Books integrate with vanilla book furniture:

- **Lecterns:** Right-click an empty vanilla **Lectern** with a Lore Book to place one book on the lectern (natively via `minecraft:lectern_books` on `1.21.1`; via main-hand placement handler on `1.20.1`). Right-clicking the filled lectern opens **vanilla's lectern book reader**, redstone comparators read page progress normally, and taking the book or breaking the lectern returns the exact Lore Book item.
  - Note: reading a Lore Book directly on a lectern opens vanilla's lectern screen and does not mark the entry as read in your Codex. On `1.21.1`, long-title books (>32 characters) still work on lecterns because `WrittenBookContent.title` is bounded to 32 characters; on `1.20.1`, vanilla's lectern screen enforces vanilla's 32-character title check.
- **Chiseled Bookshelves:** Both `rpg_lore:lore_book` and `rpg_lore:lore_codex` belong to the `minecraft:bookshelf_books` item tag (`tags/item/bookshelf_books.json` on `1.21.1`; `tags/items/bookshelf_books.json` on `1.20.1`), so they can be inserted into and removed from vanilla Chiseled Bookshelves alongside written books, with full comparator output.

> [!NOTE]
> Placing a **Lore Codex** on a Lectern works too: right-clicking a Codex-holding lectern with your main hand opens the interacting player's own synced Codex browser rather than vanilla's empty book reader. See [The Lore Codex](LORE_CODEX.md#lecterns-and-chiseled-bookshelves).

## How lore books are found in the world

Server owners and modpacks control where each book appears using three additive acquisition systems:

| Source | How players obtain books | Default state |
|---|---|---|
| **Mob & boss drops** | Killed mobs drop matching books based on mob type/tag (including specific bosses), biome, dimension, Y-level, time of day, weather, and Looting enchantment | Enabled (`acquisition.enableEntityDrops = true`); default global chance `0.05` on player-killed hostile mobs |
| **Loot tables (chests, fishing, gameplay)** | Books inject into named non-entity loot tables such as dungeon chests, temple chests, or fishing loot (at most one book per table roll) | Enabled (`acquisition.enableLootTables = true`) |
| **Advancements** | Earning a configured advancement unlocks a book directly in your Codex or delivers a one-time physical copy into your inventory | Enabled (`acquisition.enableAdvancements = true`) |

On a brand-new installation without a custom pack or datapack, RPG Lore creates one starter book (`config/rpg_lore/books/the_fallen_kingdom.json`, *"The Fallen Kingdom"*) that drops from any player-killed hostile mob.
