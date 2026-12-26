package com.rpglore.gametest;

import com.rpglore.RpgLoreMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * Test-only mod entrypoint loaded exclusively by {@code runGameTestServer}.
 * Never packaged into the production JAR.
 */
@Mod(RpgLoreMod.MODID + "_gametest")
public final class RpgLoreGameTestsEntrypoint {

    public RpgLoreGameTestsEntrypoint(IEventBus modBus) {
        modBus.addListener(this::onRegisterGameTests);
    }

    private void onRegisterGameTests(final RegisterGameTestsEvent event) {
        event.register(RpgLoreGameTests.class);
        event.register(EntityDropGameTests.class);
    }
}
