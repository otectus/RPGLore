package com.rpglore.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.rpglore.network.ModNetwork;
import com.rpglore.network.ServerboundOpenCodexPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The "open Codex" keybind. Unbound by default so it cannot collide with a vanilla
 * key on first install. Registered exclusively from {@link com.rpglore.client.RpgLoreClient}.
 */
@OnlyIn(Dist.CLIENT)
public final class LoreCodexKeyHandler {

    public static final KeyMapping OPEN_CODEX = new KeyMapping(
            "key.rpg_lore.open_codex",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(),
            "key.categories.rpg_lore");

    public static void register(IEventBus modBus) {
        modBus.addListener(LoreCodexKeyHandler::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(LoreCodexKeyHandler::onClientTick);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CODEX);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) return;

        boolean pressed = false;
        while (OPEN_CODEX.consumeClick()) {
            pressed = true;
        }
        if (pressed) {
            ModNetwork.sendToServer(ServerboundOpenCodexPacket.INSTANCE);
        }
    }

    private LoreCodexKeyHandler() {}
}
