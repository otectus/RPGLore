package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Tells the client to open the Codex screen after the server verified possession and resynced state.
 */
public record ClientboundCodexOpenScreenPacket() implements CustomPacketPayload {

    public static final ClientboundCodexOpenScreenPacket INSTANCE = new ClientboundCodexOpenScreenPacket();

    public static final CustomPacketPayload.Type<ClientboundCodexOpenScreenPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_open_screen"));

    public static final StreamCodec<ByteBuf, ClientboundCodexOpenScreenPacket> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
