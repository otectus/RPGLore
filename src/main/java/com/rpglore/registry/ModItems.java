package com.rpglore.registry;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.LoreCodexItem;
import com.rpglore.lore.LoreBookItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(RpgLoreMod.MODID);

    public static final DeferredItem<LoreBookItem> LORE_BOOK =
            ITEMS.register("lore_book", () -> new LoreBookItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<LoreCodexItem> LORE_CODEX =
            ITEMS.register("lore_codex", () -> new LoreCodexItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}
}
