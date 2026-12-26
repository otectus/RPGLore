package com.rpglore.compat;

import com.rpglore.RpgLoreMod;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;

/**
 * Safe, Curios-free facade for optional Curios API integration.
 *
 * <p>This class intentionally has ZERO imports from {@code top.theillusivec4.curios.*} so
 * loading it on a server or client without Curios installed can never trigger bytecode
 * verification against missing Curios types. All direct Curios API calls live in
 * {@link CuriosBridge}, which is only touched after {@link #isLoaded()} returns {@code true}.
 */
public final class CuriosCompat {

    private CuriosCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded("curios");
    }

    public static void registerCurio() {
        if (!isLoaded()) return;
        try {
            CuriosBridge.registerCurio();
        } catch (LinkageError e) {
            RpgLoreMod.LOGGER.warn("Curios API unavailable despite being detected, disabling Curios integration", e);
        }
    }

    public static ItemStack findCodexInCurios(Player player) {
        if (!isLoaded()) return ItemStack.EMPTY;
        try {
            return CuriosBridge.findCodexInCurios(player);
        } catch (LinkageError e) {
            RpgLoreMod.LOGGER.warn("Curios API unavailable despite being detected, disabling Curios integration", e);
            return ItemStack.EMPTY;
        }
    }

    @Nullable
    public static ExtractedCurio extractCodexFromCurios(Player player) {
        if (!isLoaded()) return null;
        try {
            return CuriosBridge.extractCodexFromCurios(player);
        } catch (LinkageError e) {
            RpgLoreMod.LOGGER.warn("Curios API unavailable despite being detected, disabling Curios integration", e);
            return null;
        }
    }

    public static boolean equipCodexInCurios(Player player, ItemStack stack, String slotId, int preferredIndex) {
        if (!isLoaded()) return false;
        try {
            return CuriosBridge.equipCodexInCurios(player, stack, slotId, preferredIndex);
        } catch (LinkageError e) {
            RpgLoreMod.LOGGER.warn("Curios API unavailable despite being detected, disabling Curios integration", e);
            return false;
        }
    }

    /** A Codex removed from a Curios slot, with the slot it should go back into. */
    public record ExtractedCurio(ItemStack stack, String slotId, int index) {}
}
