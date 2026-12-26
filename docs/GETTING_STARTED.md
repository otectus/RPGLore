# Getting started

RPG Lore is a data-driven lore book mod for Minecraft. Server owners and pack makers define custom books in JSON files or datapacks, configure how they enter the world through mob drops, loot tables, or advancements, and players collect and read them in a persistent, soul-bound **Lore Codex**.

> [!IMPORTANT]
> **Full Parity Across Both Loaders (`v2.2.2`):**
> - **NeoForge `1.21.1` (`v2.2.2`, `rpg_lore-neoforge-1.21.1-2.2.2.jar`):** Complete 2.2.2 feature parity with Forge 1.20.1, using native Minecraft 1.21.1 DataComponents, `CustomPacketPayload` protocol `3`, native lectern/bookshelf tags, optional Curios `9.x`, and automatic save/config upgrades from NeoForge `1.0.0`.
> - **Forge `1.20.1` (`v2.2.2`, `rpg_lore-2.2.2.jar`):** Complete 2.2.2 feature set for Minecraft 1.20.1 with optional Curios `5.x`.

By default, RPG Lore generates one starter example book (*The Fallen Kingdom*) so you can test the system right away. Additional books come from your server, modpack, datapacks, or your own JSON files.

## Requirements

RPG Lore must be installed on both the client and the server for multiplayer (network protocol version `3` must match on both sides).

| Component | NeoForge `1.21.1` (`v2.2.2`) | Forge `1.20.1` (`v2.2.2`) | Side | Notes |
|---|---|---|---|---|
| Minecraft | `1.21.1` (`[1.21.1,1.22)`) | `1.20.1` (`[1.20.1,1.21)`) | Client & Server | Both sides required in multiplayer |
| Mod Loader | NeoForge `[21.1.0,21.2)` (built on `21.1.268`) | Forge `[47,)` (built on `47.3.0`) | Client & Server | Java `21` on `1.21.1`; Java `17` on `1.20.1` |
| RPG Lore | `2.2.2` (`rpg_lore-neoforge-1.21.1-2.2.2.jar`) | `2.2.2` (`rpg_lore-2.2.2.jar`) | Client & Server | Network protocol `3` on both loaders |
| Curios API *(optional)* | `[9.0,)` (`9.5.1+1.21.1` on NF `<21.1.265`; `9.6.1+1.21.1` on NF `21.1.265+`) | `[5,)` (tested on `5.4.7+1.20.1`) | Client & Server | Adds a dedicated **Codex** equipment slot; mod works without it |

## Controls and keybinds

| Control | Default | Where it works | Effect |
|---|---|---|---|
| **Open Lore Codex** (`key.rpg_lore.open_codex`) | Unbound | In-game (no screen open) | Opens the Codex browser if a Lore Codex is in your inventory or Curios slot |
| Right-click **Lore Codex** | Vanilla Use | In hand | Opens your synced Lore Codex browser |
| Right-click **Lore Book** | Vanilla Use | In hand | Opens the custom book reader and marks the book as read in your Codex |
| Right-click empty **Lectern** | Vanilla Use | Main hand | Places a Lore Book or Lore Codex onto the lectern |
| Right-click filled **Lectern** | Vanilla Use | Main hand | Opens vanilla's lectern reader for a Lore Book, or opens your own Lore Codex browser if a Codex is placed |
| `Ctrl+F` | Fixed | Codex screen | Focuses the live search box |
| `Arrow Left` / `Arrow Right` | Fixed | Codex screen (search unfocused) | Turns to the previous or next Codex page |
| `Arrow Up` / `Arrow Down` | Fixed | Codex screen (search unfocused) | Moves row selection on the current page |
| `Enter` / `Numpad Enter` | Fixed | Codex screen (search unfocused) | Opens the selected collected book (or activates a focused ribbon tab; `Space` also activates focused ribbons) |
| `Right-click` / `Shift+Click` | Fixed | Codex screen ribbon tabs | Cycles Category, Filter, or Sort backward instead of forward (`Shift+Enter`/`Shift+Space` also cycles backward when focused) |
| `Esc` | Fixed | Codex screen | Unfocuses search if active; otherwise closes the screen |

## First 10 minutes

![RPG Lore Codex GUI displaying searchable chapter index tabs bordered by crimson ribbons](/screenshots/docs/rpg-lore/lore-codex-library-search.webp "Collectible Lore Codex indexes every discovered story fragment across searchable categories.")

1. **Install and launch once.** Put `rpg_lore-neoforge-1.21.1-2.2.2.jar` (or `rpg_lore-2.2.2.jar` on Forge 1.20.1, plus optional Curios API) in `mods/` and start a singleplayer world or server. On first start, RPG Lore creates:
   - `config/rpg_lore/books/the_fallen_kingdom.json` — starter example book
   - `config/rpg_lore/books/_README.txt` — quick field reference automatically maintained by the mod
   - `config/rpg_lore/client.toml` — client display settings
   - `config/rpg_lore/server.toml` (NeoForge `1.21.1` dedicated servers) or `<world>/serverconfig/rpg_lore/server.toml` (singleplayer / Forge `1.20.1`) — server settings
2. **Receive your Lore Codex.** When you log into a world for the first time (including after upgrading from NeoForge `1.0.0`), you automatically receive a **Lore Codex** (unless `codex.grantOnFirstJoin` is disabled). If your inventory is full, it spawns safely at your feet with no pickup delay.
3. **Equip or carry the Codex.** Keep it anywhere in your inventory, or place it in the dedicated **Codex** slot if Curios API is installed. Because the Codex is soul-bound by default, it cannot be dropped with `Q` and stays with you when you die.
4. **Optional: bind the hotkey.** Open *Options -> Controls -> Key Binds*, find the **RPG Lore** category, and assign a key to **Open Lore Codex** so you can open your library without keeping the Codex on your hotbar.
5. **Find your first lore book.** Hunt hostile mobs (or explore loot chests and earn advancements if your pack configures them). With default settings, any player-killed hostile mob has a 5% chance (`globalDropChance = 0.05`) to drop *The Fallen Kingdom*.
6. **Absorb and read.** Walk over a dropped Lore Book while carrying your Codex. Instead of filling your inventory, it is absorbed into your Codex with a chime and an action-bar message (`New entry: ...`). Open the Codex and click the book title or open-book icon to read it.
7. **Bank duplicates and share copies.** Picking up a second copy of a book you already own stores it as a banked spare copy (`Spare copy stored: ...`). Click the copy icon in the Codex to extract a physical copy to place on a **Lectern**, tuck into a **Chiseled Bookshelf**, or pass to a friend.
8. **Customize for your world or pack.** If you run a server or build modpacks, head to [Pack authors](PACK_AUTHORS.md), [Configuration](CONFIGURATION.md), and [Commands](COMMANDS.md) to write custom books, configure drop/chest/advancement rules, apply changes with `/rpglore reload` (config) or `/reload` (datapacks), and inspect diagnostics with `/rpglore validate`.
