package com.rpglore.client;

import com.rpglore.network.ClientboundCodexCatalogPacket;
import com.rpglore.network.ClientboundCodexCollectionEventPacket;
import com.rpglore.network.ClientboundCodexOpenBookPacket;
import com.rpglore.network.ClientboundCodexOpenScreenPacket;
import com.rpglore.network.ClientboundCodexPlayerStatePacket;

import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Physical client-only payload handler dispatcher. Only ever invoked behind an
 * {@code FMLEnvironment.dist.isClient()} guard so client classes never load on a dedicated server.
 */
public final class ClientPayloadHandler {

    private ClientPayloadHandler() {}

    public static void handleCatalog(ClientboundCodexCatalogPacket payload, IPayloadContext ctx) {
        LoreCodexClientHelper.updateCatalog(payload.revision(), payload.entries());
    }

    public static void handlePlayerState(ClientboundCodexPlayerStatePacket payload, IPayloadContext ctx) {
        LoreCodexClientHelper.updatePlayerState(payload.state());
    }

    public static void handleOpenBook(ClientboundCodexOpenBookPacket payload, IPayloadContext ctx) {
        LoreCodexClientHelper.openBookFromCodex(payload.bookStack());
    }

    public static void handleCollectionEvent(ClientboundCodexCollectionEventPacket payload, IPayloadContext ctx) {
        LoreCodexClientHelper.showCollectionEvent(payload.bookTitle(), payload.duplicate());
    }

    public static void handleOpenScreen(ClientboundCodexOpenScreenPacket payload, IPayloadContext ctx) {
        LoreCodexClientHelper.openCodexScreen();
    }
}
