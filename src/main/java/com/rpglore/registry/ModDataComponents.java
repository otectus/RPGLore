package com.rpglore.registry;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexSummary;
import com.rpglore.lore.LoreMeta;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom item DataComponents for RPG Lore.
 *
 * <p>{@code rpg_lore:lore_meta} keeps the exact registry ID introduced in NeoForge 1.0.0
 * so physical lore books from 1.0.0 worlds migrate seamlessly.
 */
public final class ModDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RpgLoreMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LoreMeta>> LORE_META =
            DATA_COMPONENTS.registerComponentType("lore_meta", builder -> builder
                    .persistent(LoreMeta.CODEC)
                    .networkSynchronized(LoreMeta.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CodexSummary>> CODEX_SUMMARY =
            DATA_COMPONENTS.registerComponentType("codex_summary", builder -> builder
                    .persistent(CodexSummary.CODEC)
                    .networkSynchronized(CodexSummary.STREAM_CODEC));

    private ModDataComponents() {}
}
