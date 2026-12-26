package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexService;
import com.rpglore.codex.CodexTrackingData;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.config.ServerConfig;
import com.rpglore.lore.LoreBookDefinition;
import com.rpglore.lore.LoreBookItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

public record ServerboundCodexOpenBookPacket(String bookId) implements CustomPacketPayload {

    private static final int MAX_BOOK_ID_LENGTH = 256;

    public static final CustomPacketPayload.Type<ServerboundCodexOpenBookPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_request_open_book"));

    public static final StreamCodec<ByteBuf, ServerboundCodexOpenBookPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(MAX_BOOK_ID_LENGTH), ServerboundCodexOpenBookPacket::bookId,
                    ServerboundCodexOpenBookPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundCodexOpenBookPacket packet, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        if (!ServerConfig.CODEX_ENABLED.get()) return;
        if (packet.bookId.isEmpty()) return;

        CodexTrackingData data = CodexTrackingData.getInstance();
        if (data == null) return;

        // Server-authoritative: only allow reading books in this player's own collection
        if (!data.hasBook(player.getUUID(), packet.bookId)) return;

        Optional<LoreBookDefinition> optDef = LoreBookRegistry.getById(packet.bookId);
        if (optDef.isEmpty()) return;

        // Opening the book marks it read
        CodexService service = CodexService.get();
        if (service != null) {
            service.markRead(player, packet.bookId);
        }

        ItemStack bookStack = LoreBookItem.createStack(optDef.get(), player.registryAccess());
        ModNetwork.sendToPlayer(new ClientboundCodexOpenBookPacket(bookStack), player);
    }
}
