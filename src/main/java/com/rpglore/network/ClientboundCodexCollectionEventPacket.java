package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from server to client when a lore book is absorbed into the Codex.
 */
public record ClientboundCodexCollectionEventPacket(String bookTitle, boolean duplicate)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundCodexCollectionEventPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_collection_event"));

    public static final StreamCodec<ByteBuf, ClientboundCodexCollectionEventPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, ClientboundCodexCollectionEventPacket::bookTitle,
                    ByteBufCodecs.BOOL, ClientboundCodexCollectionEventPacket::duplicate,
                    ClientboundCodexCollectionEventPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
