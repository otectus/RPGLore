package com.rpglore.lore;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;

/**
 * Custom DataComponent payload carried by {@link LoreBookItem} stacks under
 * {@code rpg_lore:lore_meta}.
 *
 * <p>Backward compatibility with NeoForge 1.0.0: the first six fields keep the exact
 * JSON/NBT names shipped in {@code rpg_lore-1.0.0_1.21.1-neoforge.jar}
 * ({@code lore_id}, {@code title_color}, {@code author_color}, {@code description},
 * {@code description_color}, {@code hide_generation}). Newer 2.2.2 fields
 * ({@code title}, {@code show_glint}, {@code category}, {@code codex_exclude}) are all
 * optional with defaults so existing 1.0.0 lore books decode cleanly on world upgrade.
 */
public record LoreMeta(
        String loreId,
        Optional<String> titleColor,
        Optional<String> authorColor,
        Optional<String> description,
        Optional<String> descriptionColor,
        boolean hideGeneration,
        Optional<String> fullTitle,
        boolean showGlint,
        Optional<String> category,
        boolean codexExclude
) {

    public static final Codec<LoreMeta> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("lore_id").forGetter(LoreMeta::loreId),
            Codec.STRING.optionalFieldOf("title_color").forGetter(LoreMeta::titleColor),
            Codec.STRING.optionalFieldOf("author_color").forGetter(LoreMeta::authorColor),
            Codec.STRING.optionalFieldOf("description").forGetter(LoreMeta::description),
            Codec.STRING.optionalFieldOf("description_color").forGetter(LoreMeta::descriptionColor),
            Codec.BOOL.optionalFieldOf("hide_generation", false).forGetter(LoreMeta::hideGeneration),
            Codec.STRING.optionalFieldOf("title").forGetter(LoreMeta::fullTitle),
            Codec.BOOL.optionalFieldOf("show_glint", true).forGetter(LoreMeta::showGlint),
            Codec.STRING.optionalFieldOf("category").forGetter(LoreMeta::category),
            Codec.BOOL.optionalFieldOf("codex_exclude", false).forGetter(LoreMeta::codexExclude)
    ).apply(inst, LoreMeta::new));

    private static final StreamCodec<ByteBuf, Optional<String>> OPT_STRING =
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8);

    public static final StreamCodec<ByteBuf, LoreMeta> STREAM_CODEC = StreamCodec.of(
            (buf, meta) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, meta.loreId());
                OPT_STRING.encode(buf, meta.titleColor());
                OPT_STRING.encode(buf, meta.authorColor());
                OPT_STRING.encode(buf, meta.description());
                OPT_STRING.encode(buf, meta.descriptionColor());
                ByteBufCodecs.BOOL.encode(buf, meta.hideGeneration());
                OPT_STRING.encode(buf, meta.fullTitle());
                ByteBufCodecs.BOOL.encode(buf, meta.showGlint());
                OPT_STRING.encode(buf, meta.category());
                ByteBufCodecs.BOOL.encode(buf, meta.codexExclude());
            },
            buf -> new LoreMeta(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    OPT_STRING.decode(buf),
                    OPT_STRING.decode(buf),
                    OPT_STRING.decode(buf),
                    OPT_STRING.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    OPT_STRING.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    OPT_STRING.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)
            )
    );
}
