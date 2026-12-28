# The Lore Codex

> [!IMPORTANT]
> **Forge `1.20.1` (`v2.2.2`) feature:** The **Lore Codex** system—including soul-bound storage, spare-copy banking, Curios slot integration, and the 2.2.2 ribbon browser—is part of **RPG Lore `2.2.2` on Forge `1.20.1`**. The legacy **NeoForge `1.21.1` (`1.0.0`)** CurseForge build (`rpg_lore-1.0.0_1.21.1-neoforge.jar`) predates the Lore Codex.

The **Lore Codex** (`rpg_lore:lore_codex`) is a soul-bound personal library that absorbs Lore Books you pick up, organizes your collection, tracks unread entries and favorites, and banks duplicate books as extractable spare copies.

## Obtaining and carrying the Codex

![Inventory showing the Crimson Lore Codex equipped inside the dedicated Curios Charm/Book slot](/screenshots/docs/rpg-lore/lore-codex-curios-slot.webp "Equip the Lore Codex in your Curios slot to check entries with a single keybind.")

- **First-join grant:** By default (`codex.grantOnFirstJoin = true`), every player automatically receives a Lore Codex the first time they join the world. If your inventory is full, the Codex spawns directly at your feet with no pickup delay.
- **Reset behavior:** The first-join grant flag persists per world even if an operator runs `/rpglore codex reset`. If you need another physical Codex item, an operator can grant one with `/rpglore codex give <player>`.
- **Where to carry it:** Keep the Codex anywhere in your inventory, or equip it in the dedicated **Codex** slot if **Curios API** is installed. Auto-collection, hotkey opening, and death protection work identically from inventory or Curios.
- **Item appearance & tooltip:** The Lore Codex displays in bold dark purple with a permanent enchantment glint. Its inventory tooltip shows your synced `Collected: X / Y` count (counting Codex-eligible books only) and notes `Leaving duplicates on the ground` when duplicate-blocking mode is active.
- **Creative mode:** Available in the **Tools & Utilities** creative tab whenever `codex.enabled` is `true` (and server config is loaded).

![Lore Codex item tooltip displaying live collected chapter totals inside the inventory](/screenshots/docs/rpg-lore/lore-codex-inventory-tooltip.webp "Hover over the Lore Codex in your inventory to check live collection progress and duplicate mode.")

## Soul-bound death and drop protection

When `codex.soulbound = true` (default) and `codex.enabled = true`:

- **Cannot be dropped accidentally:** Attempting to toss the Codex (`Q` or dragging out of your inventory) cancels the drop and returns it to your inventory.
- **Kept through death:** On death (when `keepInventory` is `false`), RPG Lore removes the Codex from your inventory or Curios slot before drops scatter, parks it in world save data (`pending_codex`), and restores it on respawn—returning it to the same Curios slot and index if available, or placing it back into your inventory. A safety net on `LivingDropsEvent` also catches any Codex that reaches the drop list.
- **Disconnect-safe:** If you disconnect between dying and respawning, your stashed Codex is automatically restored on your next login.
- **With `keepInventory` enabled:** Vanilla and Curios keep your items directly, so RPG Lore skips stashing to avoid duplicating the item.

## Auto-collection and spare-copy banking

When `codex.autoCollect = true` and you carry a Codex in your inventory or Curios slot, walking over a physical **Lore Book** feeds it directly into your Codex instead of your inventory:

![HUD action-bar prompt announcing New entry unlocked in Lore Codex while exploring ruins](/screenshots/docs/rpg-lore/new-lore-unlocked-toast.webp "Subtle HUD alerts notify players whenever world exploration unlocks a new Codex entry.")

- **First discovery (master entry):** The book is recorded permanently in your collection as unread, stamped with the world's current game time, and removed from the ground. You hear a chime (`1.2` pitch) and see `New entry: <Title>` above your hotbar (both configurable in [Client configuration](CONFIGURATION.md#client-configuration)).
- **Excluded books:** Books configured with `"codex_exclude": true` (or blank template books without a valid `lore_id` NBT string) bypass the Codex and go into your inventory as normal items.
- **Duplicate books (spare bank):** Picking up a book you have already collected banks it as an extractable **spare copy** (capped at **99** spare copies per book; pickups beyond 99 are still consumed while keeping the cap at 99). Duplicates play a lower-pitch chime (`0.8` pitch) and show `Spare copy stored: <Title>`.
- **Leaving duplicates on the ground:** When `codex.allowDuplicatePrevention = true` (default), click the **Duplicates** icon button at the top-right of the Codex screen to toggle duplicate handling:
  - **Stacked books with green check (default):** Absorb duplicates as banked spare copies.
  - **Single book with red cross:** Leave duplicate Lore Books on the ground so other players can pick them up or you can leave them behind.

## Extracting physical copies

Your permanent *master* entry in the Codex is never consumed or removed when reading. To pull a physical `Lore Book` item out into your inventory:

1. Check that `codex.allowCopy = true` on the server and that the book shows an active **copy icon** (at least 1 banked spare copy). If no spares are banked, the icon is greyed out and extraction is blocked.
2. Make sure at least one inventory slot is free (extraction is rejected with `Your inventory is full. Make room before copying.` so an unpickable copy isn't dropped).
3. Click the **copy icon** on the entry row. One banked spare copy is consumed, a page-turn sound plays, and a physical `Lore Book` is placed in your inventory with its **generation** incremented by `+1` (capped at `3` / *Tattered*).

## Browsing the Codex screen

Open the Codex by right-clicking the item in hand, right-clicking a Codex placed on a Lectern (main hand), or pressing your **Open Lore Codex** keybind while carrying it. Opening the Codex does not pause singleplayer.

### Header, search, and page layout

- **8 entries per page:** Each page lists up to 8 books with previous/next page arrows (playing a page-turn sound) and a `page / total` counter at the bottom.
- **Framed live search:** Type in the framed parchment search bar (with the magnifier icon) to filter live across book **titles**, **authors**, **categories**, and pack-defined **tags**. A clickable **clear (`×`) button** appears on the right side of the search bar whenever text is entered. Uncollected entries whose names are hidden (`???`) never match non-empty search queries.
- **View memory:** Your active category, filter, sort, page, and selection are preserved whenever you close the Codex or return from reading a book. Search text is also remembered unless `codex_display.rememberSearch = false`.

### Ribbon tabs

![RPG Lore screenshot showing codex category tab in Minecraft](/screenshots/docs/rpg-lore/rpglore-codex-category-tab.webp "Compact crimson swallowtail icon ribbons along the right edge cycle Category, Filter, and Sort states.")

Three compact crimson icon-only bookmark tabs extend from the right edge of the Codex, pulling outward smoothly on hover or focus and displaying woven gold trim, clasp, and icon highlights whenever set to a non-default option. Hovering a tab reveals its full localized state and cycling hint. **Left-click** cycles forward; **Right-click** or **Shift+Click** cycles backward:

| Ribbon | Values | What it does |
|---|---|---|
| **Category** *(tag icon)* | `All`, each category in the pack (alphabetical), `Uncategorized` *(when any book lacks a category)* | Filters entries to a specific category |
| **Filter** *(funnel icon)* | `All`, `Collected`, `Unread`, `Favorites`, `Missing` | Filters by collection, read status, or favorite star |
| **Sort** *(bars + arrow icon)* | `Default`, `Title`, `Category`, `Recent` | `Default` puts unread collected books first, then read collected books, then missing books. `Recent` sorts newest discoveries to the top |

### Row icons and tooltips

Each row shows up to five interactive elements from left to right:

1. **Crimson wax-seal unread marker:** Shown next to collected books you have not opened yet (toggleable via client config `codex_display.showUnreadMarkers`).
2. **Favorite star / Antique padlock:** Collected books show a clickable star to favorite or unfavorite the entry (persisted per player on the server). Uncollected books display an **antique padlock** icon in this column.
3. **Book title:** Colored using the book's `title_color` once collected (bright colors are automatically darkened via `CodexColorUtil` into deep manuscript ink for parchment legibility; omitted colors use dark ink `#21140C`). Uncollected entries show `???` by default (or muted ink titles if `codex.revealUncollectedNames = true`). Clicking anywhere in a collected row's title column opens the book.
4. **Copy icon:** *(Shown when `codex.allowCopy = true`)* Shows banked spare count on hover (`X spare copies` or `No spare copies`). Click when active to extract a physical copy.
5. **Open-book icon:** Opens the book reader immediately and marks the book as read.

Hovering over a row displays a detailed tooltip:
- **Collected books:** Full title, author, category, series and series order (`Series: <name> (<order>)`, if set), Read/Unread state, spare copy count (when `codex.allowCopy = true`), and Favorite / Not a favorite status.
- **Uncollected books:** Title (when revealed) or `???`, category (if set), and `Hint: <discovery_hint>` if the book defines one and `codex.enableDiscoveryHints = true`.

### Keyboard navigation

| Shortcut | Behavior |
|---|---|
| `Ctrl+F` | Focuses the search bar |
| `Esc` | Clears focus from the search bar first; press again to close the Codex |
| `Arrow Left` / `Arrow Right` | Turns Codex pages (when search box is not focused) |
| `Arrow Up` / `Arrow Down` | Moves the highlight selection across rows on the current page |
| `Enter` / `Numpad Enter` | Opens the currently highlighted collected book (or activates a focused ribbon/button; `Space` also activates focused buttons, and holding `Shift` cycles ribbons backward) |

## Lecterns and Chiseled Bookshelves

- **Lecterns:** Right-click an empty Lectern while holding a Lore Codex in your **main hand** to place it. Right-clicking a Lectern holding a Lore Codex (main hand) opens the interacting player's **own** synced Codex screen (not a snapshot of whoever placed it). Breaking the lectern or taking the item returns the Codex.
- **Chiseled Bookshelves:** Because `rpg_lore:lore_codex` is tagged in `minecraft:bookshelf_books`, you can store a Codex in a Chiseled Bookshelf. Note that the **Open Lore Codex** hotkey only works while you are carrying the Codex in your inventory or Curios slot—not when it is stored in a lectern or bookshelf.
