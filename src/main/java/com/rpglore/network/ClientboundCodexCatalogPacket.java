package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexCatalogEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * The book catalog as this player is allowed to see it. Only sent when the client's
 * cached revision is stale, or when the redaction of an entry changed for this player.
 */
public record ClientboundCodexCatalogPacket(int revision, List<CodexCatalogEntry> entries)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundCodexCatalogPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_catalog"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundCodexCatalogPacket> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> {
                        buf.writeVarInt(packet.revision);
                        buf.writeCollection(packet.entries, (b, e) -> e.write(b));
                    },
                    buf -> {
                        int rev = buf.readVarInt();
                        List<CodexCatalogEntry> list = buf.readCollection(ArrayList::new, CodexCatalogEntry::read);
                        return new ClientboundCodexCatalogPacket(rev, List.copyOf(list));
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
