package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import com.rpglore.codex.CodexService;
import com.rpglore.codex.LoreCodexItem;
import com.rpglore.config.ServerConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent when the player presses the open-Codex keybind. Server verifies possession in
 * inventory or Curios before syncing and telling the client to open the screen.
 */
public record ServerboundOpenCodexPacket() implements CustomPacketPayload {

    public static final ServerboundOpenCodexPacket INSTANCE = new ServerboundOpenCodexPacket();

    public static final CustomPacketPayload.Type<ServerboundOpenCodexPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_open_screen_request"));

    public static final StreamCodec<ByteBuf, ServerboundOpenCodexPacket> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundOpenCodexPacket packet, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        if (!ServerConfig.CODEX_ENABLED.get()) return;

        CodexService service = CodexService.get();
        if (service == null) return;

        if (LoreCodexItem.findCodex(player).isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("rpg_lore.codex.keybind.no_codex"), true);
            return;
        }

        service.resyncPlayer(player);
        ModNetwork.sendToPlayer(ClientboundCodexOpenScreenPacket.INSTANCE, player);
    }
}
