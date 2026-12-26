package com.rpglore.client;

import com.rpglore.RpgLoreMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * Physical client-only entrypoint. Never instantiated or classloaded on a dedicated server.
 */
@Mod(value = RpgLoreMod.MODID, dist = Dist.CLIENT)
public final class RpgLoreClient {

    public RpgLoreClient(IEventBus modBus) {
        LoreCodexKeyHandler.register(modBus);
    }
}
