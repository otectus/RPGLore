package com.rpglore.loot;

import com.mojang.serialization.MapCodec;
import com.rpglore.RpgLoreMod;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, RpgLoreMod.MODID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<LoreBookLootModifier>> LORE_BOOK_DROPS =
            LOOT_MODIFIER_SERIALIZERS.register("lore_drops", LoreBookLootModifier.CODEC);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<LootTableLoreModifier>> LOOT_TABLE_DROPS =
            LOOT_MODIFIER_SERIALIZERS.register("loot_table_drops", LootTableLoreModifier.CODEC);

    private ModLootModifiers() {}
}
