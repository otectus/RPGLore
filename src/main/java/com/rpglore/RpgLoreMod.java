package com.rpglore;

import com.mojang.logging.LogUtils;
import com.rpglore.acquisition.AdvancementAcquisitionHandler;
import com.rpglore.codex.CodexEventHandler;
import com.rpglore.codex.CodexService;
import com.rpglore.codex.CodexTrackingData;
import com.rpglore.command.RpgLoreCommands;
import com.rpglore.compat.CuriosCompat;
import com.rpglore.config.BooksConfigLoader;
import com.rpglore.config.ClientConfig;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.config.LoreCatalogBuilder;
import com.rpglore.config.ServerConfig;
import com.rpglore.data.DatapackLoreReloadListener;
import com.rpglore.data.LoreTrackingData;
import com.rpglore.loot.ModLootModifiers;
import com.rpglore.lore.LoreBookLecternHandler;
import com.rpglore.network.ModNetwork;
import com.rpglore.registry.ModDataComponents;
import com.rpglore.registry.ModItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

@Mod(RpgLoreMod.MODID)
public class RpgLoreMod {
    public static final String MODID = "rpg_lore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RpgLoreMod(IEventBus modEventBus, ModContainer container) {
        // Register DeferredRegisters on MOD bus
        ModItems.ITEMS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModLootModifiers.LOOT_MODIFIER_SERIALIZERS.register(modEventBus);

        // Register configs with subfolder paths (matching 1.0.0 and Forge 2.2.2)
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC, "rpg_lore/server.toml");
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, "rpg_lore/client.toml");

        // MOD bus listeners
        modEventBus.addListener(ModNetwork::registerPayloads);
        modEventBus.addListener(this::onCommonSetup);
        modEventBus.addListener(this::onBuildCreativeTabContents);

        // GAME bus listeners
        NeoForge.EVENT_BUS.addListener(this::onServerStarting);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onAddReloadListener);
        NeoForge.EVENT_BUS.addListener(this::onDatapackSync);

        // Gameplay handlers
        NeoForge.EVENT_BUS.register(CodexEventHandler.class);
        NeoForge.EVENT_BUS.register(LoreBookLecternHandler.class);
        NeoForge.EVENT_BUS.register(AdvancementAcquisitionHandler.class);

        LOGGER.info("RPG Lore initializing");
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        if (CuriosCompat.isLoaded()) {
            event.enqueueWork(CuriosCompat::registerCurio);
        }
    }

    private void onBuildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.LORE_BOOK.get());
            // Server config may not be loaded yet if tabs build outside a world;
            // reading an unloaded config value throws, so hide the Codex until it is.
            if (ServerConfig.SPEC.isLoaded() && ServerConfig.CODEX_ENABLED.get()) {
                event.accept(ModItems.LORE_CODEX.get());
            }
        }
    }

    private void onServerStarting(final ServerStartingEvent event) {
        ServerLevel overworld = event.getServer().overworld();

        // Set up persistent per-player copy tracking from the overworld's saved data
        LoreTrackingData trackingData = LoreTrackingData.getOrCreate(overworld);
        LoreBookRegistry.setTrackingData(trackingData);

        // Set up Codex tracking data and service
        CodexTrackingData codexData = CodexTrackingData.getOrCreate(overworld);
        CodexTrackingData.setInstance(codexData);
        CodexService.init(codexData);

        // The datapack layer was already filled by DatapackLoreReloadListener during world load;
        // adding the config layer on top produces the merged catalog.
        BooksConfigLoader.ensureDefaults();
        BooksConfigLoader.ConfigLayerResult configLayer = BooksConfigLoader.loadConfigLayer();
        if (configLayer.catastrophic()) {
            LOGGER.error("Config lore books could not be scanned; keeping the datapack catalog only");
        } else {
            LoreCatalogBuilder.setConfigLayer(configLayer.entries());
        }
        LoreCatalogBuilder.rebuild();

        // Prune stale entries from both tracking systems
        trackingData.pruneStaleEntries(LoreBookRegistry.getAllBookIds());
        codexData.pruneStaleEntries(LoreBookRegistry.getCodexEligibleIds());
    }

    private void onAddReloadListener(final AddReloadListenerEvent event) {
        event.addListener(new DatapackLoreReloadListener());
    }

    /**
     * A full datapack sync (no specific player) means the server just reloaded its resources,
     * so the catalog may have moved under every online player. A single joining player already
     * gets a resync from the login handler.
     */
    private void onDatapackSync(final OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        CodexService service = CodexService.get();
        if (server != null && service != null) {
            service.pruneAndResync(server);
        }
    }

    private void onServerStopped(final ServerStoppedEvent event) {
        // Clear tracking data references to avoid holding stale world data
        LoreBookRegistry.setTrackingData(null);
        CodexTrackingData.setInstance(null);
        CodexService.clear();
    }

    private void onRegisterCommands(final RegisterCommandsEvent event) {
        RpgLoreCommands.register(event.getDispatcher());
    }
}
