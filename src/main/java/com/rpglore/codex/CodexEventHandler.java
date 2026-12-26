package com.rpglore.codex;

import com.rpglore.RpgLoreMod;
import com.rpglore.acquisition.LoreAcquisitionService;
import com.rpglore.compat.CuriosCompat;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.config.ServerConfig;
import com.rpglore.lore.LoreBookDefinition;
import com.rpglore.lore.LoreBookItem;
import com.rpglore.network.ClientboundCodexCollectionEventPacket;
import com.rpglore.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Optional;
import java.util.UUID;

/**
 * Handles all Codex-related NeoForge events:
 * - Soul-binding (keep on death, including Curios slots)
 * - Initial grant on first login
 * - Auto-collection: lore books go INTO the Codex instead of inventory
 * - Drop prevention when soul-bound
 */
public final class CodexEventHandler {

    private CodexEventHandler() {}

    /**
     * Pulls the Codex out of the dying player before the inventory is emptied into
     * drops, and parks it in save data until the respawn clone arrives.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!ServerConfig.CODEX_ENABLED.get() || !ServerConfig.CODEX_SOULBOUND.get()) return;

        // With keepInventory, vanilla (and Curios) already carry everything over;
        // stashing on top of that would duplicate the Codex.
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        CodexTrackingData data = CodexTrackingData.getInstance();
        if (data == null) return;

        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof LoreCodexItem) {
                inv.setItem(i, ItemStack.EMPTY);
                data.stashCodex(player.getUUID(), stack, null, 0, player.registryAccess());
                return;
            }
        }

        // Otherwise the Codex is worn in a Curios slot — remember which one
        if (CuriosCompat.isLoaded()) {
            CuriosCompat.ExtractedCurio extracted = CuriosCompat.extractCodexFromCurios(player);
            if (extracted != null) {
                data.stashCodex(player.getUUID(), extracted.stack(), extracted.slotId(),
                        extracted.index(), player.registryAccess());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (event.isCanceled()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!ServerConfig.CODEX_ENABLED.get() || !ServerConfig.CODEX_SOULBOUND.get()) return;

        CodexTrackingData data = CodexTrackingData.getInstance();
        if (data == null) return;

        // Safety net: if onLivingDeath missed the Codex (another mod moved it), stash
        // it from the drops list rather than letting it fall on the ground.
        event.getDrops().removeIf(drop -> {
            if (!(drop.getItem().getItem() instanceof LoreCodexItem)) return false;
            RpgLoreMod.LOGGER.warn("Codex reached death drops for {} — stashing via safety net",
                    player.getName().getString());
            data.stashCodex(player.getUUID(), drop.getItem(), null, 0, player.registryAccess());
            return true;
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        restoreStashedCodex(player);
    }

    /** Gives a stashed Codex back, preferring the Curios slot it was worn in. */
    private static void restoreStashedCodex(ServerPlayer player) {
        CodexTrackingData data = CodexTrackingData.getInstance();
        if (data == null) return;

        CodexTrackingData.StashedCodex stash = data.popStashedCodex(player.getUUID(), player.registryAccess());
        if (stash == null) return;

        if (!LoreCodexItem.findCodex(player).isEmpty()) {
            RpgLoreMod.LOGGER.warn("Discarding stashed Codex for {} — player already has one",
                    player.getName().getString());
            return;
        }

        if (stash.curioSlot() == null || !CuriosCompat.isLoaded()
                || !CuriosCompat.equipCodexInCurios(player, stash.stack(), stash.curioSlot(), stash.curioIndex())) {
            player.getInventory().placeItemBackInInventory(stash.stack());
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (!ServerConfig.CODEX_ENABLED.get() || !ServerConfig.CODEX_SOULBOUND.get()) return;

        if (event.getEntity().getItem().getItem() instanceof LoreCodexItem) {
            event.getPlayer().getInventory().add(event.getEntity().getItem());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) return;

        // Catch a stash left behind by a logout between death and respawn
        if (!serverPlayer.isDeadOrDying()) {
            restoreStashedCodex(serverPlayer);
        }

        if (!ServerConfig.CODEX_ENABLED.get()) return;

        CodexService service = CodexService.get();
        if (service == null) return;

        if (ServerConfig.CODEX_GRANT_ON_FIRST_JOIN.get()) {
            service.grantCodex(serverPlayer);
        }

        // Warm the client's Codex cache so the first open of the session shows the
        // real collection (and its toggle button) instead of empty placeholder data.
        service.resyncPlayer(serverPlayer);
    }

    /**
     * Drops the player's cached catalog revision so their next login re-sends the
     * catalog rather than trusting a client cache from a previous session.
     */
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CodexService service = CodexService.get();
        if (service == null) return;
        service.forgetPlayer(event.getEntity().getUUID());
    }

    /**
     * When a lore book is picked up it feeds into the Codex instead of the inventory:
     * - New book: recorded as the permanent, readable master copy.
     * - Duplicate of a collected book: banked as an extractable spare copy, UNLESS
     *   "leave on ground" is enabled — in which case pickup is denied via {@code TriState.FALSE}.
     * - Unknown or codex-excluded definitions: left alone so the physical book goes into
     *   inventory normally rather than being destroyed.
     */
    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (event.canPickup().isFalse()) return;
        if (!ServerConfig.CODEX_ENABLED.get() || !ServerConfig.CODEX_AUTO_COLLECT.get()) return;
        if (!(event.getPlayer() instanceof ServerPlayer serverPlayer)) return;

        ItemEntity itemEntity = event.getItemEntity();
        if (!itemEntity.isAlive()) return;

        // NeoForge fires ItemEntityPickupEvent.Pre before vanilla checks pickupDelay and target.
        // Honor both unless another listener explicitly forced pickup with TriState.TRUE.
        if (!event.canPickup().isTrue()) {
            if (itemEntity.hasPickUpDelay()) return;
            UUID target = itemEntity.getTarget();
            if (target != null && !target.equals(serverPlayer.getUUID())) return;
        }

        ItemStack pickedUp = itemEntity.getItem();
        if (pickedUp.isEmpty() || !(pickedUp.getItem() instanceof LoreBookItem)) return;

        String bookId = LoreBookItem.getLoreId(pickedUp);
        if (bookId == null || bookId.isEmpty()) return;

        // Books excluded from Codex go to inventory normally
        if (LoreBookItem.isCodexExcluded(pickedUp)) return;

        // Must have a Codex (inventory or Curios)
        ItemStack codexStack = LoreCodexItem.findCodex(serverPlayer);
        if (codexStack.isEmpty()) return;

        CodexTrackingData data = CodexTrackingData.getInstance();
        if (data == null) return;

        CodexService service = CodexService.get();
        if (service == null) return;

        // If the definition was removed or marked codex_exclude since this physical stack was
        // created (e.g., on world upgrade), let the player pick up the physical book safely.
        Optional<LoreBookDefinition> optDef = LoreBookRegistry.getById(bookId);
        if (optDef.isEmpty() || optDef.get().codexExclude()) return;

        boolean duplicate = data.hasBook(serverPlayer.getUUID(), bookId);

        if (duplicate) {
            // "Leave on ground": deny the pickup, do not absorb (book stays in the world)
            if (data.isPreventDuplicates(serverPlayer.getUUID())) {
                event.setCanPickup(TriState.FALSE);
                return;
            }
            service.bankDuplicate(serverPlayer, bookId);
        } else {
            LoreAcquisitionService.CollectResult result = LoreAcquisitionService.collect(
                    serverPlayer, bookId, LoreAcquisitionService.LoreAcquisitionSource.PICKUP);
            if (result != LoreAcquisitionService.CollectResult.NEWLY_COLLECTED
                    && result != LoreAcquisitionService.CollectResult.ALREADY_COLLECTED) {
                return;
            }
        }

        // Consume one book (usually the whole stack since maxStackSize is 1)
        if (pickedUp.getCount() > 1) {
            pickedUp.shrink(1);
        } else {
            itemEntity.discard();
        }

        // Prevent vanilla pickup logic from also adding this item to inventory
        event.setCanPickup(TriState.FALSE);

        String title = optDef.get().title();
        ModNetwork.sendToPlayer(
                new ClientboundCodexCollectionEventPacket(title, duplicate), serverPlayer);
    }
}
