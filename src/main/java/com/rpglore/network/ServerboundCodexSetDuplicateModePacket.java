package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexService;
import com.rpglore.config.ServerConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Chooses what happens to duplicate lore books: {@code storeAsSpare = true} banks spares,
 * {@code false} leaves them on the ground (idempotent).
 */
public record ServerboundCodexSetDuplicateModePacket(boolean storeAsSpare)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerboundCodexSetDuplicateModePacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_set_duplicate_mode"));

    public static final StreamCodec<ByteBuf, ServerboundCodexSetDuplicateModePacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, ServerboundCodexSetDuplicateModePacket::storeAsSpare,
                    ServerboundCodexSetDuplicateModePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundCodexSetDuplicateModePacket packet, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        if (!ServerConfig.CODEX_ENABLED.get() || !ServerConfig.CODEX_ALLOW_DUPLICATE_PREVENTION.get()) return;

        CodexService service = CodexService.get();
        if (service == null) return;

        service.setDuplicateMode(player, packet.storeAsSpare);
    }
}
