package com.rpglore.compat;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.LoreCodexItem;
import com.rpglore.compat.CuriosCompat.ExtractedCurio;
import com.rpglore.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import javax.annotation.Nullable;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Direct Curios 9.x API bridge. Only ever classloaded through {@link CuriosCompat} after
 * {@code ModList.get().isLoaded("curios")} is confirmed {@code true}.
 */
final class CuriosBridge {

    private CuriosBridge() {}

    static void registerCurio() {
        CuriosApi.registerCurio(ModItems.LORE_CODEX.get(), new ICurioItem() {});
        RpgLoreMod.LOGGER.info("Registered Lore Codex with Curios API");
    }

    static ItemStack findCodexInCurios(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(stack -> stack.getItem() instanceof LoreCodexItem))
                .map(slotResult -> slotResult.stack())
                .orElse(ItemStack.EMPTY);
    }

    @Nullable
    static ExtractedCurio extractCodexFromCurios(Player player) {
        AtomicReference<ExtractedCurio> result = new AtomicReference<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.findFirstCurio(stack -> stack.getItem() instanceof LoreCodexItem)
                        .ifPresent(slotResult -> {
                            SlotContext ctx = slotResult.slotContext();
                            ItemStack removed = slotResult.stack().copy();
                            handler.setEquippedCurio(ctx.identifier(), ctx.index(), ItemStack.EMPTY);
                            result.set(new ExtractedCurio(removed, ctx.identifier(), ctx.index()));
                        }));
        return result.get();
    }

    static boolean equipCodexInCurios(Player player, ItemStack stack, String slotId, int preferredIndex) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.getStacksHandler(slotId))
                .map(stacksHandler -> {
                    IDynamicStackHandler stacks = stacksHandler.getStacks();
                    if (preferredIndex >= 0 && preferredIndex < stacks.getSlots()
                            && stacks.getStackInSlot(preferredIndex).isEmpty()) {
                        stacks.setStackInSlot(preferredIndex, stack);
                        return true;
                    }
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        if (stacks.getStackInSlot(i).isEmpty()) {
                            stacks.setStackInSlot(i, stack);
                            return true;
                        }
                    }
                    return false;
                })
                .orElse(false);
    }
}
