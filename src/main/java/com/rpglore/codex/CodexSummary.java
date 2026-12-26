package com.rpglore.codex;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Lightweight cached tooltip summary stored on a {@link LoreCodexItem} stack under
 * {@code rpg_lore:codex_summary}. Authoritative collection data always lives in server
 * {@link CodexTrackingData}; this component only feeds the item's inventory tooltip.
 */
public record CodexSummary(int collectedCount, int totalCount, boolean preventDuplicates) {

    public static final Codec<CodexSummary> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.optionalFieldOf("collected_count", 0).forGetter(CodexSummary::collectedCount),
            Codec.INT.optionalFieldOf("total_count", 0).forGetter(CodexSummary::totalCount),
            Codec.BOOL.optionalFieldOf("prevent_duplicates", false).forGetter(CodexSummary::preventDuplicates)
    ).apply(inst, CodexSummary::new));

    public static final StreamCodec<ByteBuf, CodexSummary> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CodexSummary::collectedCount,
            ByteBufCodecs.VAR_INT, CodexSummary::totalCount,
            ByteBufCodecs.BOOL, CodexSummary::preventDuplicates,
            CodexSummary::new
    );
}
