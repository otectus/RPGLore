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
 * Sets or clears the favorite flag on a collected book (idempotent).
 */
public record ServerboundCodexSetFavoritePacket(String bookId, boolean favorite)
        implements CustomPacketPayload {

    private static final int MAX_BOOK_ID_LENGTH = 256;

    public static final CustomPacketPayload.Type<ServerboundCodexSetFavoritePacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_set_favorite"));

    public static final StreamCodec<ByteBuf, ServerboundCodexSetFavoritePacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(MAX_BOOK_ID_LENGTH), ServerboundCodexSetFavoritePacket::bookId,
                    ByteBufCodecs.BOOL, ServerboundCodexSetFavoritePacket::favorite,
                    ServerboundCodexSetFavoritePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundCodexSetFavoritePacket packet, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        if (!ServerConfig.CODEX_ENABLED.get()) return;
        if (packet.bookId.isEmpty()) return;

        CodexService service = CodexService.get();
        if (service == null) return;

        service.setFavorite(player, packet.bookId, packet.favorite);
    }
}
