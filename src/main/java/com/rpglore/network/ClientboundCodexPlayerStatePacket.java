package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexPlayerState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The player's own Codex state (collected entries, read/favorite flags, spare counts
 * and the config flags the UI gates on). Sent on every mutation.
 */
public record ClientboundCodexPlayerStatePacket(CodexPlayerState state)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundCodexPlayerStatePacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_player_state"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundCodexPlayerStatePacket> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> packet.state.write(buf),
                    buf -> new ClientboundCodexPlayerStatePacket(CodexPlayerState.read(buf))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
