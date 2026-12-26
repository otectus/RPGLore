package com.rpglore.network;

import com.rpglore.codex.CodexCatalogEntry;
import com.rpglore.codex.CodexPlayerState;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies wire serialization round-trips and payload safety bounds for NeoForge 1.21.1
 * {@code CustomPacketPayload} codecs.
 */
class CodexPayloadRoundTripTest {

    @Test
    void catalogPayloadRoundTripsFullAndRedactedEntries() {
        CodexCatalogEntry full = new CodexCatalogEntry(
                "rpg_lore:fallen_kingdom", "The Fallen Kingdom", "Unknown",
                "History", "FFD700", List.of("ruins", "war"),
                "Slay undead at night.", "Old Realm", 1, false);
        CodexCatalogEntry redacted = CodexCatalogEntry.redacted(
                "rpg_lore:secret_tome", "Secrets", "Look in dungeons.", 2);

        ClientboundCodexCatalogPacket original =
                new ClientboundCodexCatalogPacket(7, List.of(full, redacted));

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClientboundCodexCatalogPacket.STREAM_CODEC.encode(buf, original);
        ClientboundCodexCatalogPacket decoded = ClientboundCodexCatalogPacket.STREAM_CODEC.decode(buf);

        assertEquals(original, decoded);
        assertEquals(0, buf.readableBytes());
        assertTrue(decoded.entries().get(1).hidden());
        assertNull(decoded.entries().get(1).title());
        assertNull(decoded.entries().get(1).author());
    }

    @Test
    void playerStatePayloadRoundTripsFlagsSparesAndConfigGates() {
        byte flags = CodexPlayerState.Entry.packFlags(true, true);
        CodexPlayerState state = new CodexPlayerState(
                5,
                List.of(new CodexPlayerState.Entry("rpg_lore:fallen_kingdom", flags, 4, 98765L)),
                false, true, true, false, true
        );
        ClientboundCodexPlayerStatePacket original = new ClientboundCodexPlayerStatePacket(state);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClientboundCodexPlayerStatePacket.STREAM_CODEC.encode(buf, original);
        ClientboundCodexPlayerStatePacket decoded = ClientboundCodexPlayerStatePacket.STREAM_CODEC.decode(buf);

        assertEquals(original, decoded);
        assertEquals(0, buf.readableBytes());
        assertTrue(decoded.state().allowRunCommandClicks());
        assertTrue(decoded.state().entries().get(0).read());
        assertTrue(decoded.state().entries().get(0).favorite());
        assertEquals(4, decoded.state().entries().get(0).spares());
    }

    @Test
    void collectionEventAndServerboundPayloadsRoundTrip() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        var event = new ClientboundCodexCollectionEventPacket("The Fallen Kingdom", true);
        ClientboundCodexCollectionEventPacket.STREAM_CODEC.encode(buf, event);
        assertEquals(event, ClientboundCodexCollectionEventPacket.STREAM_CODEC.decode(buf));

        var openBook = new ServerboundCodexOpenBookPacket("rpg_lore:book_a");
        ServerboundCodexOpenBookPacket.STREAM_CODEC.encode(buf, openBook);
        assertEquals(openBook, ServerboundCodexOpenBookPacket.STREAM_CODEC.decode(buf));

        var copyBook = new ServerboundCodexCopyBookPacket("rpg_lore:book_a");
        ServerboundCodexCopyBookPacket.STREAM_CODEC.encode(buf, copyBook);
        assertEquals(copyBook, ServerboundCodexCopyBookPacket.STREAM_CODEC.decode(buf));

        var fav = new ServerboundCodexSetFavoritePacket("rpg_lore:book_a", true);
        ServerboundCodexSetFavoritePacket.STREAM_CODEC.encode(buf, fav);
        assertEquals(fav, ServerboundCodexSetFavoritePacket.STREAM_CODEC.decode(buf));

        var dupMode = new ServerboundCodexSetDuplicateModePacket(false);
        ServerboundCodexSetDuplicateModePacket.STREAM_CODEC.encode(buf, dupMode);
        assertEquals(dupMode, ServerboundCodexSetDuplicateModePacket.STREAM_CODEC.decode(buf));

        assertEquals(0, buf.readableBytes());
    }

    @Test
    void oversizedBookIdIsRejectedAtWireCodecBoundary() {
        String oversized = "rpg_lore:" + "a".repeat(300);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        assertThrows(EncoderException.class, () ->
                ServerboundCodexOpenBookPacket.STREAM_CODEC.encode(
                        buf, new ServerboundCodexOpenBookPacket(oversized)));
    }
}
