# RPG Lore — NeoForge 1.21.1 Mod

## Quick Reference
- **Mod ID**: `rpg_lore`
- **Package**: `com.rpglore`
- **MC**: 1.21.1 | **NeoForge**: 21.1.268 (`[21.1.0,21.2)`) | **Java**: 21
- **Mappings**: Mojmap + Parchment `2024.11.17`
- **Paired Forge Repo**: `/home/otectus/Projects/Mods/RPGLore` (Forge 1.20.1, `v2.2.2`)

## Build & Verification
Use `/home/otectus/Projects/.mcmod-tools/gradlew-quiet.sh`:
- `compileJava` — compile production sources
- `check` — runs JUnit 5 tests (`test`) and `checkSideAndCompatIsolation`
- `runGameTestServer` — runs all headless NeoForge GameTests (add `-PwithCuriosRuntime=true` to test with Curios `9.6.1+1.21.1`)
- `runData` — regenerates item/block tags into `src/generated/resources`
- `jar` — builds production JAR (`build/libs/rpg_lore-neoforge-1.21.1-2.2.2.jar`; excludes `gametest` sourceSet)

## Project Structure
- `acquisition/` — `LoreAcquisitionService` (`collect`, `hasCollected`, `grantLore`), `LoreCollectedEvent` (on `NeoForge.EVENT_BUS`), `AdvancementAcquisitionHandler`
- `client/` — strictly client-only entrypoint (`RpgLoreClient`), `ClientPayloadHandler`, `LoreBookScreen`, `LoreCodexScreen`, `RibbonButton`, keybind handler, and client helpers
- `codex/` — Lore Codex item, `CodexSummary` DataComponent, `CodexService`, `CodexTrackingData` (`SavedData`), `CodexEventHandler`, filtering/sorting, parchment contrast (`CodexColorUtil`)
- `command/` — `/rpglore` commands (`reload`, `validate`, `give`, `list`, `collection`, `codex ...`)
- `compat/` — `CuriosCompat` (zero Curios imports) + `CuriosBridge` (isolated Curios 9.x API calls)
- `config/` — `ServerConfig`, `ClientConfig`, `BooksConfigLoader`, `LoreBookRegistry`, `LoreCatalogBuilder`, `LoreReloadReport`
- `data/` — `LoreTrackingData` (`SavedData`), `DatapackLoreReloadListener`, `DataGenerators`, tag providers
- `loot/` — `ModLootModifiers`, `LoreBookLootModifier`, `LootTableLoreModifier` (`MapCodec` GLMs)
- `lore/` — `LoreBookItem`, `LoreMeta` (backward-compatible 1.0.0 DataComponent), `LoreBookParser`, `LoreBookLecternHandler`, `BookTextLayout`, drop conditions, validation reports
- `network/` — `ModNetwork` (protocol `"3"`) and 10 `CustomPacketPayload` records (5 clientbound, 5 serverbound)
- `registry/` — `ModItems`, `ModDataComponents`
- `src/gametest/` — isolated `rpg_lore_gametest` mod sourceSet (never packaged in release JAR)
- `src/generated/resources/` — datagen output (`minecraft:bookshelf_books`, `minecraft:lectern_books`)

## Key Dependencies
- **NeoForge** `21.1.0+` (required, built on `21.1.268`)
- **Curios API** `[9.0,)` (optional soft dep; `9.5.1+1.21.1` on NeoForge `<21.1.265`, `9.6.1+1.21.1` on NeoForge `21.1.265+`)

## Architectural Invariants
- Never import `net.minecraft.client.*` outside `com.rpglore.client.*` (enforced by `checkSideAndCompatIsolation` and `check_mod.py`).
- Never import `top.theillusivec4.curios.*` outside `com.rpglore.compat.CuriosBridge` (enforced by `checkSideAndCompatIsolation`).
- Preserve the 6 NeoForge `1.0.0` `LoreMeta` field names (`lore_id`, `title_color`, `author_color`, `description`, `description_color`, `hide_generation`) for existing-world compatibility, and keep `WrittenBookContent.title` truncated to <=32 chars while storing full titles in `LoreMeta.fullTitle`.
- Keep all `SavedData` and Codex mutations on the server main thread; clear static world state on `ServerStoppedEvent`.
- License: MIT
