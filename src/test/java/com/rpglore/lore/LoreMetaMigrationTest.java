package com.rpglore.lore;

import com.mojang.serialization.DataResult;
import com.rpglore.codex.CodexSummary;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies backward-compatible decoding of NeoForge 1.0.0 {@code rpg_lore:lore_meta}
 * components, 2.2.2 {@link LoreMeta} and {@link CodexSummary} serialization round-trips,
 * and safe 32-character truncation for vanilla {@code WrittenBookContent}.
 */
class LoreMetaMigrationTest {

    @Test
    void legacyNeoForge100LoreMetaNbtDecodesWithSafeDefaults() {
        // Exact 6-field NBT structure written by rpg_lore-1.0.0_1.21.1-neoforge.jar
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putString("lore_id", "rpg_lore:the_fallen_kingdom");
        legacyTag.putString("title_color", "FFD700");
        legacyTag.putString("description", "A weathered tome.");
        legacyTag.putBoolean("hide_generation", true);

        DataResult<LoreMeta> result = LoreMeta.CODEC.parse(NbtOps.INSTANCE, legacyTag);
        LoreMeta meta = result.getOrThrow();

        assertEquals("rpg_lore:the_fallen_kingdom", meta.loreId());
        assertEquals(Optional.of("FFD700"), meta.titleColor());
        assertEquals(Optional.empty(), meta.authorColor());
        assertEquals(Optional.of("A weathered tome."), meta.description());
        assertEquals(Optional.empty(), meta.descriptionColor());
        assertTrue(meta.hideGeneration());
        // New 2.2.2 fields default safely
        assertEquals(Optional.empty(), meta.fullTitle());
        assertTrue(meta.showGlint(), "1.0.0 books must retain enchantment glint by default");
        assertEquals(Optional.empty(), meta.category());
        assertFalse(meta.codexExclude(), "1.0.0 books must remain eligible for Codex collection");
    }

    @Test
    void fullLoreMetaRoundTripsThroughNbtCodecAndStreamCodec() {
        LoreMeta original = new LoreMeta(
                "my_pack:chronicles/long_book",
                Optional.of("FFD700"),
                Optional.of("AAAAAA"),
                Optional.of("Long description"),
                Optional.of("55FFFF"),
                false,
                Optional.of("A Chronicle Whose Full Title Exceeds Thirty-Two Characters"),
                false,
                Optional.of("History"),
                true
        );

        Tag encoded = LoreMeta.CODEC.encodeStart(NbtOps.INSTANCE, original).getOrThrow();
        LoreMeta fromNbt = LoreMeta.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertEquals(original, fromNbt);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        LoreMeta.STREAM_CODEC.encode(buf, original);
        LoreMeta fromStream = LoreMeta.STREAM_CODEC.decode(buf);
        assertEquals(original, fromStream);
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void codexSummaryRoundTripsThroughNbtAndStreamCodec() {
        CodexSummary original = new CodexSummary(12, 40, true);

        Tag encoded = CodexSummary.CODEC.encodeStart(NbtOps.INSTANCE, original).getOrThrow();
        assertEquals(original, CodexSummary.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow());

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CodexSummary.STREAM_CODEC.encode(buf, original);
        assertEquals(original, CodexSummary.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void writtenBookTitleTruncationCapsAt32Characters() {
        String exact32 = "12345678901234567890123456789012";
        assertEquals(exact32, LoreBookItem.truncateForWrittenBook(exact32));

        String longTitle = "The Unabridged Chronicle of the Fallen Sunken Kingdom of Ardath";
        String truncated = LoreBookItem.truncateForWrittenBook(longTitle);
        assertEquals(32, truncated.length());
        assertTrue(longTitle.startsWith(truncated));

        assertEquals("", LoreBookItem.truncateForWrittenBook(null));
    }
}
