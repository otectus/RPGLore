package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Requests extraction of a physical copy of a book from the Codex into the player's inventory.
 */
public record ServerboundCodexCopyBookPacket(String bookId) implements CustomPacketPayload {

    private static final int MAX_BOOK_ID_LENGTH = 256;

    public static final CustomPacketPayload.Type<ServerboundCodexCopyBookPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_copy_book"));

    public static final StreamCodec<ByteBuf, ServerboundCodexCopyBookPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(MAX_BOOK_ID_LENGTH), ServerboundCodexCopyBookPacket::bookId,
                    ServerboundCodexCopyBookPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundCodexCopyBookPacket packet, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        if (packet.bookId.isEmpty()) return;

        CodexService service = CodexService.get();
        if (service == null) return;

        CodexService.ExtractResult result = service.extractCopy(player, packet.bookId);
        switch (result) {
            case INVENTORY_FULL -> player.displayClientMessage(
                    Component.translatable("rpg_lore.codex.copy.inventory_full"), false);
            case NO_COPIES -> player.displayClientMessage(
                    Component.translatable("rpg_lore.codex.copy.no_copies"), false);
            default -> { /* SUCCESS / DISABLED / INVALID: no message */ }
        }
    }
}
