# Compatibility

## Platform variants and version parity

Both supported Minecraft editions share full **`v2.2.2`** feature parity:

| Variant | Release Artifact | Loader & Java | Feature Scope |
|---|---|---|---|
| **NeoForge `1.21.1`** | `rpg_lore-neoforge-1.21.1-2.2.2.jar` (`v2.2.2`) | NeoForge `[21.1.0,21.2)` (built on `21.1.268`), Java `21` | Full 2.2.2 feature parity built on native 1.21.1 DataComponents, `CustomPacketPayload` protocol `3`, native `minecraft:lectern_books` & `minecraft:bookshelf_books` tags, optional Curios `9.x`, public Java API, and automatic upgrade from NeoForge `1.0.0` |
| **Forge `1.20.1`** | `rpg_lore-2.2.2.jar` (`v2.2.2`) | Forge `[47,)` (built on `47.3.0`), Java `17` | Full 2.2.2 release with Forge `SimpleChannel` protocol `3`, item NBT storage, optional Curios `5.x`, and public Java API |

## Curios API (optional)

**Curios API** is an optional soft dependency on both client and server (`ordering = "AFTER"`):

- **NeoForge `1.21.1`:** Requires Curios `[9.0,)`.
  - Use **`curios-neoforge-9.5.1+1.21.1`** on NeoForge `21.1.0`–`21.1.264` (tested on NeoForge `21.1.250`).
  - Use **`curios-neoforge-9.6.1+1.21.1`** on NeoForge `21.1.265+` (tested on NeoForge `21.1.268`; Curios `9.6.1` enforces a minimum of NeoForge `21.1.265`).
  - Uses singular item tag `data/curios/tags/item/codex.json`, `CuriosApi.registerCurio(...)`, and `CuriosApi.getCuriosInventory(player)`.
- **Forge `1.20.1`:** Requires Curios `[5,)` (tested against `5.4.7+1.20.1`), using plural tag `data/curios/tags/items/codex.json`.
- **Dedicated `Codex` slot:** RPG Lore registers a single `codex` Curios slot (`size: 1`) on `minecraft:player` (`data/rpg_lore/curios/slots/codex.json` and `data/rpg_lore/curios/entities/codex.json`) with a 16×16 empty-slot silhouette (`rpg_lore:slot/empty_codex_slot`).
- **Full feature parity:** Auto-collection on pickup, the **Open Lore Codex** keybind, and first-join/existing-Codex checks all detect a Codex equipped in a Curios slot.
- **Soul-bound Curios restoration:** When `codex.soulbound = true` and `keepInventory` is `false`, a Codex worn in a Curios slot is stashed with its exact `curio_slot` identifier and slot index on death and returned to that slot on respawn (falling back to another empty slot of that type, or inventory if full).
- **Without Curios installed:** All Curios calls are strictly isolated inside `CuriosBridge` behind `ModList.get().isLoaded("curios")` (with zero Curios imports in `CuriosCompat`); the mod works completely standalone using inventory slots.

## Vanilla blocks and tags

- **Chiseled Bookshelves:** `minecraft:bookshelf_books` (`data/minecraft/tags/item/bookshelf_books.json` on `1.21.1`; `tags/items/` on `1.20.1`) includes both `rpg_lore:lore_book` and `rpg_lore:lore_codex`.
- **Lecterns:**
  - On **NeoForge `1.21.1`**, both `rpg_lore:lore_book` and `rpg_lore:lore_codex` belong to vanilla's `minecraft:lectern_books` item tag (`data/minecraft/tags/item/lectern_books.json`), enabling native vanilla lectern placement. `LoreBookLecternHandler` intercepts main-hand right-click on a Codex-holding lectern to open the interacting player's synced Codex browser. Because `WrittenBookContent.title` is safely bounded to 32 characters while full titles live in `rpg_lore:lore_meta`, even >32-character lore books display cleanly on vanilla lecterns.
  - On **Forge `1.20.1`**, `LoreBookLecternHandler` handles both lectern placement and Codex lectern opening.

## Multiplayer and networking

- **Both sides required:** RPG Lore enforces network protocol `"3"` symmetrically on both NeoForge `1.21.1` (`RegisterPayloadHandlersEvent` / `CustomPacketPayload`) and Forge `1.20.1` (`SimpleChannel`). Clients and servers must both run `2.2.x` protocol-3 builds.
- **Server-authoritative Codex state:** Collection state, read flags, favorites, discovery timestamps, spare banks, and duplicate mode live in server `SavedData` (`data/rpg_lore_codex.dat`). Clients cannot forge acquisitions or read hidden book names when `codex.revealUncollectedNames = false` (redacted entries omit `title`, `author`, `titleColor`, `tags`, and `series` on the wire).
- **Revision-based sync:** The full Codex catalog is only resent when the registry revision changes (after `/rpglore reload` or `/reload` modifies definitions) or when a hidden entry flips between redacted and revealed. Normal read/favorite/spare updates send only the compact player-state packet.

## Localization

RPG Lore ships **60 language files** under `assets/rpg_lore/lang/`, covering all item names, Codex controls, ribbon labels and cycling hints, Curios slot names, tooltips, keybinds, and `/rpglore` command responses.

## Upgrading from NeoForge `1.0.0`, existing worlds, and mod removal

- **Upgrading from NeoForge `1.0.0` (`rpg_lore-1.0.0_1.21.1-neoforge.jar`) -> `2.2.2`:**
  - Always back up your world before upgrading.
  - Existing `rpg_lore:lore_book` items keep their exact registry ID (`rpg_lore:lore_book`), `minecraft:written_book_content`, and `rpg_lore:lore_meta` DataComponent (all 6 `1.0.0` fields decode cleanly with safe defaults for new optional fields). Previously acquired books remain readable in-hand and auto-collect into the Codex on pickup.
  - Existing `config/rpg_lore/books/*.json` definitions remain valid without edits; `_README.txt` upgrades to v3 automatically.
  - Existing `server.toml` (`[drops]`) and `client.toml` (`[display]`) settings are preserved while `[acquisition]`, `[codex]`, `[reader]`, and `[codex_display]` are added with defaults.
  - Players logging into an upgraded world receive a starter Lore Codex on first join if `codex.grantOnFirstJoin = true`.
- **Adding to an existing world:** Safe at any time. Existing players receive a Lore Codex on their next login if `codex.grantOnFirstJoin = true`, and saves from RPG Lore `2.1.x` automatically migrate to save format v2 on load (marking pre-2.2.0 entries as read).
- **Removing from a world:** Removing the JAR removes `rpg_lore:lore_book` and `rpg_lore:lore_codex` items; world chunks and vanilla lecterns/bookshelves remain valid. World files `data/rpg_lore_codex.dat` and `data/rpg_lore_tracking.dat` remain harmlessly in `<world>/data/`. Back up your world before removing any content mod.

## Ecosystem interoperability

RPG Lore preserves stable IDs and API contracts for companion RPG mods:
- **MCA: Quests (`RpgLoreCompat`):** `com.rpglore.acquisition.LoreAcquisitionService` exposes `collect(ServerPlayer, String, LoreAcquisitionSource)` alongside `hasCollected(ServerPlayer, String)` and `grantLore(ServerPlayer, String)`, and posts `com.rpglore.acquisition.LoreCollectedEvent` (`getPlayer()`, `getLoreId()`, `getSource()`) on `NeoForge.EVENT_BUS`.
- **Runic Gods:** The `rpg_lore:lore_codex` item registry ID remains unchanged so soul-bound Codex exclusion tags (such as `never_offer`) continue resolving automatically.

## Public API for mod developers

Other mods can grant lore books into a player's Codex or react when books are collected for the first time. All calls must run on the **server main thread**.

### Granting a book (`LoreAcquisitionService`)

```java
import com.rpglore.acquisition.LoreAcquisitionService;
import com.rpglore.acquisition.LoreAcquisitionService.CollectResult;
import com.rpglore.acquisition.LoreAcquisitionService.LoreAcquisitionSource;
import net.minecraft.server.level.ServerPlayer;

CollectResult result = LoreAcquisitionService.collect(
        player,
        "rpg_lore:the_fallen_kingdom",
        LoreAcquisitionSource.API
);
```

Convenience helpers for external integrations:
- `LoreAcquisitionService.hasCollected(ServerPlayer player, String loreId)` -> `boolean`
- `LoreAcquisitionService.grantLore(ServerPlayer player, String loreId)` -> `boolean` (`true` when `NEWLY_COLLECTED`)

`CollectResult` returns one of:
- `NEWLY_COLLECTED` — book entered the Codex for the first time and `LoreCollectedEvent` was fired
- `ALREADY_COLLECTED` — player already had this entry (no change)
- `NOT_FOUND` — no loaded definition matches `loreId`
- `EXCLUDED` — book has `"codex_exclude": true`
- `CODEX_DISABLED` — `codex.enabled` is `false` or server tracking is unavailable

Available `LoreAcquisitionSource` values: `ENTITY_DROP`, `LOOT_TABLE`, `ADVANCEMENT`, `PICKUP`, `COMMAND`, `API`.

### Listening for collections (`LoreCollectedEvent`)

On **NeoForge `1.21.1`**, `LoreCollectedEvent` fires on **`NeoForge.EVENT_BUS`** (on Forge `1.20.1`, it fires on `MinecraftForge.EVENT_BUS`), server-side only, immediately after a book is added for the first time (not cancelable; duplicates and no-ops do not fire it):

```java
import com.rpglore.acquisition.LoreCollectedEvent;
import com.rpglore.acquisition.LoreAcquisitionService.LoreAcquisitionSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "your_mod_id")
public class LoreEvents {
    @SubscribeEvent
    public static void onLoreCollected(LoreCollectedEvent event) {
        ServerPlayer player = event.getPlayer();
        ResourceLocation loreId = event.getLoreId();
        LoreAcquisitionSource source = event.getSource();
        // Grant rewards, trigger quests, etc.
    }
}
```
