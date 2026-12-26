package com.rpglore.client;

import com.rpglore.lore.LoreBookItem;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Client-only helper for opening lore book screens.
 * Kept in a separate class so that {@link LoreBookItem} can load on a dedicated server
 * without pulling in client-only classes.
 */
@OnlyIn(Dist.CLIENT)
public final class LoreBookClientHelper {

    public static void openBookScreen(ItemStack stack) {
        Minecraft.getInstance().setScreen(new LoreBookScreen(stack));
    }

    private LoreBookClientHelper() {}
}
