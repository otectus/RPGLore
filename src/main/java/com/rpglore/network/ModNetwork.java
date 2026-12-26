package com.rpglore.network;

import com.rpglore.client.ClientPayloadHandler;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers all RPG Lore NeoForge 1.21.1 {@link CustomPacketPayload} handlers under
 * protocol version {@code "3"} (matching Forge 2.2.2 semantics).
 *
 * <p>Clientbound handlers are gated through {@link FMLEnvironment#dist} so
 * {@link ClientPayloadHandler} and client-only screen classes never load on a dedicated server.
 */
public final class ModNetwork {

    public static final String PROTOCOL_VERSION = "3";

    private ModNetwork() {}

    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // Clientbound (server -> client)
        registrar.playToClient(
                ClientboundCodexCatalogPacket.TYPE,
                ClientboundCodexCatalogPacket.STREAM_CODEC,
                (payload, ctx) -> {
                    if (FMLEnvironment.dist.isClient()) {
                        ClientPayloadHandler.handleCatalog(payload, ctx);
                    }
                }
        );

        registrar.playToClient(
                ClientboundCodexPlayerStatePacket.TYPE,
                ClientboundCodexPlayerStatePacket.STREAM_CODEC,
                (payload, ctx) -> {
                    if (FMLEnvironment.dist.isClient()) {
                        ClientPayloadHandler.handlePlayerState(payload, ctx);
                    }
                }
        );

        registrar.playToClient(
                ClientboundCodexOpenBookPacket.TYPE,
                ClientboundCodexOpenBookPacket.STREAM_CODEC,
                (payload, ctx) -> {
                    if (FMLEnvironment.dist.isClient()) {
                        ClientPayloadHandler.handleOpenBook(payload, ctx);
                    }
                }
        );

        registrar.playToClient(
                ClientboundCodexCollectionEventPacket.TYPE,
                ClientboundCodexCollectionEventPacket.STREAM_CODEC,
                (payload, ctx) -> {
                    if (FMLEnvironment.dist.isClient()) {
                        ClientPayloadHandler.handleCollectionEvent(payload, ctx);
                    }
                }
        );

        registrar.playToClient(
                ClientboundCodexOpenScreenPacket.TYPE,
                ClientboundCodexOpenScreenPacket.STREAM_CODEC,
                (payload, ctx) -> {
                    if (FMLEnvironment.dist.isClient()) {
                        ClientPayloadHandler.handleOpenScreen(payload, ctx);
                    }
                }
        );

        // Serverbound (client -> server; executed on main server thread by default)
        registrar.playToServer(
                ServerboundCodexOpenBookPacket.TYPE,
                ServerboundCodexOpenBookPacket.STREAM_CODEC,
                ServerboundCodexOpenBookPacket::handle
        );

        registrar.playToServer(
                ServerboundCodexCopyBookPacket.TYPE,
                ServerboundCodexCopyBookPacket.STREAM_CODEC,
                ServerboundCodexCopyBookPacket::handle
        );

        registrar.playToServer(
                ServerboundCodexSetFavoritePacket.TYPE,
                ServerboundCodexSetFavoritePacket.STREAM_CODEC,
                ServerboundCodexSetFavoritePacket::handle
        );

        registrar.playToServer(
                ServerboundCodexSetDuplicateModePacket.TYPE,
                ServerboundCodexSetDuplicateModePacket.STREAM_CODEC,
                ServerboundCodexSetDuplicateModePacket::handle
        );

        registrar.playToServer(
                ServerboundOpenCodexPacket.TYPE,
                ServerboundOpenCodexPacket.STREAM_CODEC,
                ServerboundOpenCodexPacket::handle
        );
    }

    public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendToPlayer(CustomPacketPayload payload, ServerPlayer player) {
        // GameTest mock players use a channel-less Connection; skip network dispatch when disconnected.
        if (player.connection == null || !player.connection.getConnection().isConnected()) return;
        PacketDistributor.sendToPlayer(player, payload);
    }
}
