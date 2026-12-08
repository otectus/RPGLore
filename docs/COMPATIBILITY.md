# Compatibility

## Curios API (optional)

**Curios API** (`[5,)`, tested against `5.4.7+1.20.1`) is an optional soft dependency on both client and server:

- **Dedicated `Codex` slot:** RPG Lore registers a single `codex` Curios slot (`size: 1`) on `minecraft:player` with an empty-slot icon (`rpg_lore:slot/empty_codex_slot`) and attaches the `ICurio` capability to `rpg_lore:lore_codex` via `data/curios/tags/items/codex.json`.
- **Full feature parity:** Auto-collection on pickup, the **Open Lore Codex** keybind, and first-join/existing-Codex checks all detect a Codex equipped in a Curios slot.
- **Soul-bound Curios restoration:** When `codex.soulbound = true` and `keepInventory` is `false`, a Codex worn in a Curios slot is stashed with its exact `curio_slot` identifier and slot index on death and returned to that slot on respawn (falling back to another empty slot of that type, or inventory if full).
- **Without Curios installed:** All `CuriosCompat` calls are guarded behind `ModList.get().isLoaded("curios")`; the mod works identically using inventory slots.

## Vanilla blocks and tags

- **Chiseled Bookshelves:** `data/minecraft/tags/items/bookshelf_books.json` includes both `rpg_lore:lore_book` and `rpg_lore:lore_codex`.
- **Lecterns:** Vanilla's `LecternBlock` hardcodes `written_book` and `writable_book`, so `LoreBookLecternHandler` handles right-clicking empty lecterns with a `Lore Book` or `Lore Codex` in the main hand.
  - A `Lore Book` on a lectern opens vanilla's lectern book reader and drives comparator output naturally.
  - A `Lore Codex` on a lectern opens the interacting player's own synced Codex browser rather than vanilla's empty-book UI.

## Multiplayer and networking

- **Both sides required:** RPG Lore uses Forge `SimpleChannel` (`rpg_lore:main`) with `PROTOCOL_VERSION = "3"` enforced symmetrically. Clients and servers must both install RPG Lore `2.2.2` (matching protocol `3`).
- **Server-authoritative Codex state:** Collection state, read flags, favorites, discovery timestamps, spare banks, and duplicate mode live in server `SavedData` (`data/rpg_lore_codex.dat`). Clients cannot forge acquisitions or read hidden book names when `codex.revealUncollectedNames = false` (redacted entries omit `title`, `author`, `tags`, and `series` on the wire).
- **Revision-based sync:** The full Codex catalog is only resent when the registry revision changes (after `/rpglore reload` or `/reload` modifies definitions) or when a hidden entry flips to collected. Normal read/favorite/spare updates send only the compact player-state packet.

## Localization

RPG Lore ships **60 language files** under `assets/rpg_lore/lang/`, covering all item names, Codex controls, ribbon labels, Curios slot names, tooltips, keybinds, and `/rpglore` command responses.

## Existing worlds and mod removal

- **Adding to an existing world:** Safe at any time. Existing players receive a Lore Codex on their next login if `codex.grantOnFirstJoin = true`, and saves from RPG Lore `2.1.x` automatically migrate to save format v2 on load (marking pre-2.2.0 entries as read).
- **Removing from a world:** Removing the JAR removes `rpg_lore:lore_book` and `rpg_lore:lore_codex` items; world chunks and vanilla lecterns/bookshelves remain valid. World files `data/rpg_lore_codex.dat` and `data/rpg_lore_tracking.dat` remain harmlessly in `<world>/data/`. Back up your world before removing any content mod.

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

`CollectResult` returns one of:
- `NEWLY_COLLECTED` — book entered the Codex for the first time and `LoreCollectedEvent` was fired
- `ALREADY_COLLECTED` — player already had this entry (no change)
- `NOT_FOUND` — no loaded definition matches `loreId`
- `EXCLUDED` — book has `"codex_exclude": true`
- `CODEX_DISABLED` — `codex.enabled` is `false` or server tracking is unavailable

Available `LoreAcquisitionSource` values: `ENTITY_DROP`, `LOOT_TABLE`, `ADVANCEMENT`, `PICKUP`, `COMMAND`, `API`.

### Listening for collections (`LoreCollectedEvent`)

`LoreCollectedEvent` fires on the **Forge event bus** (`MinecraftForge.EVENT_BUS`), server-side only, immediately after a book is added for the first time (not cancelable; duplicates and no-ops do not fire it):

```java
import com.rpglore.acquisition.LoreCollectedEvent;
import com.rpglore.acquisition.LoreAcquisitionService.LoreAcquisitionSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "your_mod_id")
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
