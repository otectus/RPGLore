package com.rpglore.gametest;

import com.mojang.authlib.GameProfile;
import com.rpglore.RpgLoreMod;
import com.rpglore.acquisition.LoreAcquisitionService;
import com.rpglore.acquisition.LoreCollectedEvent;
import com.rpglore.codex.CodexService;
import com.rpglore.codex.CodexTrackingData;
import com.rpglore.codex.LoreCodexItem;
import com.rpglore.compat.CuriosCompat;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.data.LoreTrackingData;
import com.rpglore.lore.DropCondition;
import com.rpglore.lore.LoreBookDefinition;
import com.rpglore.lore.LoreBookItem;
import com.rpglore.lore.LoreBookParser;
import com.rpglore.lore.LoreMeta;
import com.rpglore.lore.acquisition.AcquisitionRule;
import com.rpglore.network.ServerboundCodexCopyBookPacket;
import com.rpglore.network.ServerboundCodexOpenBookPacket;
import com.rpglore.network.ServerboundCodexSetDuplicateModePacket;
import com.rpglore.network.ServerboundCodexSetFavoritePacket;
import com.rpglore.network.ServerboundOpenCodexPacket;
import com.rpglore.registry.ModDataComponents;
import com.rpglore.registry.ModItems;
import com.rpglore.config.ServerConfig;
import io.netty.buffer.Unpooled;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Server-side Codex, acquisition, lectern/bookshelf, 1.0.0 migration, public API,
 * and optional Curios GameTests, run headless by {@code runGameTestServer}.
 */
@GameTestHolder(RpgLoreMod.MODID)
@PrefixGameTestTemplate(false)
public final class RpgLoreGameTests {

    private static final String TEST_BOOK_ID = "rpg_lore:gametest_book";
    private static final String LOOT_TABLE_BOOK_ID = "rpg_lore:gametest_loot_table_book";
    private static final String CODEX_ADV_BOOK_ID = "rpg_lore:gametest_codex_advancement_book";
    private static final String INVENTORY_ADV_BOOK_ID = "rpg_lore:gametest_inventory_advancement_book";
    private static final String PRUNE_BOOK_ID = "rpg_lore:gametest_prune_book";
    private static final String EXCLUDE_BOOK_ID = "rpg_lore:gametest_exclude_book";
    private static final String RESET_BOOK_ID = "rpg_lore:gametest_reset_book";
    private static final String LEGACY_BOOK_ID = "rpg_lore:gametest_legacy_100_book";
    private static final String PICKUP_BOOK_ID = "rpg_lore:gametest_pickup_book";
    private static final String API_BOOK_ID = "rpg_lore:gametest_api_book";
    private static final String TEMPLATE = "empty";

    // --- Core Codex collection & spare bank ---

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void firstCollectionIsUnreadAndStamped(GameTestHelper helper) {
        withTestBook(helper, service -> {
            ServerPlayer player = mockPlayer(helper);
            UUID uuid = player.getUUID();
            CodexTrackingData data = service.getTrackingData();

            helper.assertTrue(service.collectBook(player, TEST_BOOK_ID),
                    "first collection should report the book as newly added");
            helper.assertTrue(data.hasBook(uuid, TEST_BOOK_ID),
                    "book should be in the collected set");
            helper.assertTrue(!data.isRead(uuid, TEST_BOOK_ID),
                    "a freshly collected book must start unread");
            helper.assertTrue(data.getDiscoveredAt(uuid, TEST_BOOK_ID) > 0,
                    "discovery time should be stamped from the level game time");
            helper.assertTrue(data.getCopies(uuid, TEST_BOOK_ID) == 0,
                    "the master copy is not a spare");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void duplicateBecomesSpare(GameTestHelper helper) {
        withTestBook(helper, service -> {
            ServerPlayer player = mockPlayer(helper);
            UUID uuid = player.getUUID();
            CodexTrackingData data = service.getTrackingData();

            service.collectBook(player, TEST_BOOK_ID);
            service.bankDuplicate(player, TEST_BOOK_ID);

            helper.assertTrue(data.getCopies(uuid, TEST_BOOK_ID) == 1,
                    "banking one duplicate should leave exactly one spare");
            helper.assertTrue(data.getCollectedCount(uuid) == 1,
                    "a duplicate must not add a second collected entry");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void extractionWithoutSparesReportsNoCopies(GameTestHelper helper) {
        withTestBook(helper, service -> {
            ServerPlayer player = mockPlayer(helper);
            service.collectBook(player, TEST_BOOK_ID);

            CodexService.ExtractResult result = service.extractCopy(player, TEST_BOOK_ID);
            helper.assertTrue(result == CodexService.ExtractResult.NO_COPIES,
                    "extraction at zero spares should return NO_COPIES, got " + result);
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void extractionWithSpareConsumesSpareAndIncrementsGeneration(GameTestHelper helper) {
        withTestBook(helper, service -> {
            ServerPlayer player = mockPlayer(helper);
            UUID uuid = player.getUUID();
            service.collectBook(player, TEST_BOOK_ID);
            service.bankDuplicate(player, TEST_BOOK_ID);

            CodexService.ExtractResult result = service.extractCopy(player, TEST_BOOK_ID);
            helper.assertTrue(result == CodexService.ExtractResult.SUCCESS,
                    "expected SUCCESS extracting spare, got " + result);
            helper.assertTrue(service.getTrackingData().getCopies(uuid, TEST_BOOK_ID) == 0,
                    "spare count should decrement to 0");
            helper.assertTrue(service.getTrackingData().hasBook(uuid, TEST_BOOK_ID),
                    "master copy must remain collected");

            ItemStack extracted = ItemStack.EMPTY;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (TEST_BOOK_ID.equals(loreIdOf(s))) {
                    extracted = s;
                    break;
                }
            }
            helper.assertTrue(!extracted.isEmpty(), "extracted book should be in player inventory");
            WrittenBookContent content = extracted.get(DataComponents.WRITTEN_BOOK_CONTENT);
            helper.assertTrue(content != null && content.generation() == 1,
                    "extracted copy generation should be incremented to 1");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void favoriteAndReadRejectUncollected(GameTestHelper helper) {
        withTestBook(helper, service -> {
            ServerPlayer player = mockPlayer(helper);
            helper.assertTrue(!service.setFavorite(player, TEST_BOOK_ID, true),
                    "favoriting an uncollected book must be rejected");
            helper.assertTrue(!service.markRead(player, TEST_BOOK_ID),
                    "marking an uncollected book read must be rejected");
        });
        helper.succeed();
    }

    // --- Loot tables & advancements ---

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void lootTableRuleInjectsIntoChest(GameTestHelper helper) {
        LoreBookDefinition book = bookWith(LOOT_TABLE_BOOK_ID, new AcquisitionRule.LootTableAcquisition(
                List.of(BuiltInLootTables.SIMPLE_DUNGEON.location()), 1.0, 1.0));

        withBook(helper, book, service -> {
            ServerPlayer player = mockPlayer(helper);

            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, Blocks.CHEST);
            BlockEntity blockEntity = helper.getBlockEntity(pos);
            helper.assertTrue(blockEntity instanceof ChestBlockEntity,
                    "expected a chest block entity, got " + blockEntity);

            ChestBlockEntity chest = (ChestBlockEntity) blockEntity;
            chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1234L);
            chest.unpackLootTable(player);

            boolean found = false;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (LOOT_TABLE_BOOK_ID.equals(loreIdOf(chest.getItem(i)))) {
                    found = true;
                    break;
                }
            }
            helper.assertTrue(found,
                    "a loot_table rule at chance 1.0 should have injected the book into the chest");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void advancementCodexDeliveryCollectsOnce(GameTestHelper helper) {
        AdvancementHolder advancement = anyAdvancement(helper);
        LoreBookDefinition book = bookWith(CODEX_ADV_BOOK_ID, new AcquisitionRule.AdvancementAcquisition(
                List.of(advancement.id()), AcquisitionRule.Delivery.CODEX));

        withBook(helper, book, service -> {
            ServerPlayer player = mockPlayer(helper);
            CodexTrackingData data = service.getTrackingData();

            NeoForge.EVENT_BUS.post(new AdvancementEvent.AdvancementEarnEvent(player, advancement));
            helper.assertTrue(data.hasBook(player.getUUID(), CODEX_ADV_BOOK_ID),
                    "earning the advancement should have collected the book");

            NeoForge.EVENT_BUS.post(new AdvancementEvent.AdvancementEarnEvent(player, advancement));
            helper.assertTrue(data.getCopies(player.getUUID(), CODEX_ADV_BOOK_ID) == 0,
                    "a second grant must not add a spare copy");
            helper.assertTrue(data.getCollectedCount(player.getUUID()) == 1,
                    "a second grant must not add a second collected entry");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void advancementInventoryDeliveryDropsWhenFullAndOnlyOnce(GameTestHelper helper) {
        AdvancementHolder advancement = anyAdvancement(helper);
        LoreBookDefinition book = bookWith(INVENTORY_ADV_BOOK_ID, new AcquisitionRule.AdvancementAcquisition(
                List.of(advancement.id()), AcquisitionRule.Delivery.INVENTORY));

        Map<String, LoreBookDefinition> previous = installBook(book);
        requireService(helper);
        requireTrackingData(helper);

        ServerPlayer player = mockPlayer(helper);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }

        NeoForge.EVENT_BUS.post(new AdvancementEvent.AdvancementEarnEvent(player, advancement));

        helper.runAfterDelay(2, () -> {
            try {
                int firstDrop = takeDroppedBooks(helper, INVENTORY_ADV_BOOK_ID);
                helper.assertTrue(firstDrop == 1,
                        "a full inventory should have made the grant drop exactly one book, got " + firstDrop);

                NeoForge.EVENT_BUS.post(new AdvancementEvent.AdvancementEarnEvent(player, advancement));
            } catch (RuntimeException e) {
                LoreBookRegistry.setBooks(previous);
                throw e;
            }

            helper.runAfterDelay(2, () -> {
                try {
                    int secondDrop = takeDroppedBooks(helper, INVENTORY_ADV_BOOK_ID);
                    helper.assertTrue(secondDrop == 0,
                            "a second grant of the same advancement must not hand out another copy, got " + secondDrop);
                    helper.succeed();
                } finally {
                    LoreBookRegistry.setBooks(previous);
                }
            });
        });
    }

    // --- Reload pruning & reset ---

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "prune_removed")
    public static void removedDefinitionIsPruned(GameTestHelper helper) {
        Map<String, LoreBookDefinition> previous = installBook(testBook(PRUNE_BOOK_ID));
        try {
            CodexService service = requireService(helper);
            ServerPlayer player = mockPlayer(helper);

            service.collectBook(player, PRUNE_BOOK_ID);
            helper.assertTrue(service.getTrackingData().hasBook(player.getUUID(), PRUNE_BOOK_ID),
                    "the book should be collected before the reload");

            LoreBookRegistry.setBooks(previous);
            service.pruneAndResync(helper.getLevel().getServer());

            helper.assertTrue(!service.getTrackingData().hasBook(player.getUUID(), PRUNE_BOOK_ID),
                    "a definition that no longer loads must be pruned from the collection");
        } finally {
            LoreBookRegistry.setBooks(previous);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "prune_excluded")
    public static void codexExcludedDefinitionIsPruned(GameTestHelper helper) {
        LoreBookDefinition book = testBook(EXCLUDE_BOOK_ID);
        Map<String, LoreBookDefinition> previous = installBook(book);
        try {
            CodexService service = requireService(helper);
            ServerPlayer player = mockPlayer(helper);

            service.collectBook(player, EXCLUDE_BOOK_ID);
            helper.assertTrue(service.getTrackingData().hasBook(player.getUUID(), EXCLUDE_BOOK_ID),
                    "the book should be collected before the reload");

            installBook(codexExcluded(book));
            service.pruneAndResync(helper.getLevel().getServer());

            helper.assertTrue(!service.getTrackingData().hasBook(player.getUUID(), EXCLUDE_BOOK_ID),
                    "a definition that turned codex_exclude must be pruned from the collection");
        } finally {
            LoreBookRegistry.setBooks(previous);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void resetPlayerClearsCollectionButKeepsGrantFlag(GameTestHelper helper) {
        Map<String, LoreBookDefinition> previous = installBook(testBook(RESET_BOOK_ID));
        try {
            CodexService service = requireService(helper);
            ServerPlayer player = mockPlayer(helper);
            UUID uuid = player.getUUID();
            CodexTrackingData data = service.getTrackingData();

            service.collectBook(player, RESET_BOOK_ID);
            service.markRead(player, RESET_BOOK_ID);
            service.setFavorite(player, RESET_BOOK_ID, true);
            service.bankDuplicate(player, RESET_BOOK_ID);
            data.markCodexGranted(uuid);

            service.resetPlayer(player);

            helper.assertTrue(data.getCollectedCount(uuid) == 0, "reset should clear collected books");
            helper.assertTrue(data.getCopies(uuid, RESET_BOOK_ID) == 0, "reset should clear spare copies");
            helper.assertTrue(!data.isRead(uuid, RESET_BOOK_ID), "reset should clear read marks");
            helper.assertTrue(!data.isFavorite(uuid, RESET_BOOK_ID), "reset should clear favorites");
            helper.assertTrue(data.getDiscoveredAt(uuid, RESET_BOOK_ID) == 0,
                    "reset should clear discovery stamps");
            helper.assertTrue(data.hasEverReceivedCodex(uuid),
                    "reset must not hand out a second initial Codex");
        } finally {
            LoreBookRegistry.setBooks(previous);
        }
        helper.succeed();
    }

    // --- Granting ---

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void grantCodexDeliversOnceToAnEmptyInventory(GameTestHelper helper) {
        CodexService service = requireService(helper);
        ServerPlayer player = mockPlayer(helper);

        helper.assertTrue(service.grantCodex(player), "the first grant should be delivered");
        helper.assertTrue(countCodexes(player) == 1, "the player should be holding exactly one Codex");

        helper.assertTrue(!service.grantCodex(player), "a second grant must be refused");
        helper.assertTrue(countCodexes(player) == 1, "a second grant must not add another Codex");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void grantCodexSkipsAPlayerWhoAlreadyHasOne(GameTestHelper helper) {
        CodexService service = requireService(helper);
        ServerPlayer player = mockPlayer(helper);
        player.getInventory().add(new ItemStack(ModItems.LORE_CODEX.get()));

        helper.assertTrue(!service.grantCodex(player),
                "granting to a player who already has a Codex should report no delivery");
        helper.assertTrue(countCodexes(player) == 1, "the player must still have exactly one Codex");
        helper.assertTrue(service.getTrackingData().hasEverReceivedCodex(player.getUUID()),
                "the grant flag should still be set so login never retries");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void grantCodexDropsAtFeetWhenInventoryIsFull(GameTestHelper helper) {
        CodexService service = requireService(helper);
        ServerPlayer player = mockPlayer(helper);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }

        helper.assertTrue(service.grantCodex(player), "a full inventory should still count as delivered");
        helper.assertTrue(service.getTrackingData().hasEverReceivedCodex(player.getUUID()),
                "the grant flag should be set once the Codex is in the world");
        helper.assertTrue(countCodexes(player) == 0,
                "the full inventory must be left exactly as it was");

        helper.runAfterDelay(2, () -> {
            int dropped = takeDroppedCodexes(helper);
            helper.assertTrue(dropped == 1,
                    "a full inventory should have dropped exactly one Codex at the player's feet, got " + dropped);

            helper.assertTrue(!service.grantCodex(player), "a second grant must be refused");
            helper.runAfterDelay(2, () -> {
                int again = takeDroppedCodexes(helper);
                helper.assertTrue(again == 0, "a refused grant must not drop anything, got " + again);
                helper.assertTrue(countCodexes(player) == 0, "and must not touch the inventory either");
                helper.succeed();
            });
        });
    }

    // --- Death and respawn ---

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "death_drop")
    public static void soulboundCodexSurvivesDeathAndClone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID uuid = UUID.randomUUID();
        boolean previousKeep = level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, level.getServer());

        try {
            CodexTrackingData data = requireService(helper).getTrackingData();
            ServerPlayer dying = mockPlayer(helper, uuid);
            dying.getInventory().add(new ItemStack(ModItems.LORE_CODEX.get()));

            DamageSource source = dying.damageSources().generic();
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(dying, source));

            helper.assertTrue(data.hasStashedCodex(uuid), "death should have stashed the Codex");
            helper.assertTrue(countCodexes(dying) == 0,
                    "the stashed Codex must be gone from the dying player's inventory");

            List<ItemEntity> drops = new ArrayList<>();
            Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
            drops.add(new ItemEntity(level, at.x, at.y, at.z,
                    new ItemStack(ModItems.LORE_CODEX.get())));
            NeoForge.EVENT_BUS.post(new LivingDropsEvent(dying, source, drops, true));
            helper.assertTrue(drops.isEmpty(),
                    "the safety net should have pulled the Codex out of the drops");

            ServerPlayer respawned = mockPlayer(helper, uuid);
            NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, dying, true));

            helper.assertTrue(countCodexes(respawned) == 1,
                    "the respawned player should hold exactly one Codex, got " + countCodexes(respawned));
            helper.assertTrue(!data.hasStashedCodex(uuid), "the stash should be empty after the clone");
        } finally {
            level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(previousKeep, level.getServer());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "death_keep")
    public static void keepInventoryLeavesTheCodexInPlace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID uuid = UUID.randomUUID();
        boolean previousKeep = level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, level.getServer());

        try {
            CodexTrackingData data = requireService(helper).getTrackingData();
            ServerPlayer dying = mockPlayer(helper, uuid);
            dying.getInventory().add(new ItemStack(ModItems.LORE_CODEX.get()));

            NeoForge.EVENT_BUS.post(new LivingDeathEvent(dying, dying.damageSources().generic()));

            helper.assertTrue(!data.hasStashedCodex(uuid),
                    "with keepInventory the Codex is carried over already — stashing would duplicate it");
            helper.assertTrue(countCodexes(dying) == 1,
                    "with keepInventory the handler must leave the inventory alone");
        } finally {
            level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(previousKeep, level.getServer());
        }
        helper.succeed();
    }

    // --- NeoForge 1.21.1 specific contracts: long titles, 1.0.0 migration, pickup, lectern/bookshelf, API, Curios ---

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void longTitleLoreBookSerializesAndSyncsCleanly(GameTestHelper helper) {
        String longTitle = "The Unabridged Chronicle of the Fallen Sunken Kingdom of Ardath";
        LoreBookDefinition base = testBook("rpg_lore:gametest_long_title");
        LoreBookDefinition longDef = new LoreBookDefinition(
                base.id(), longTitle, base.author(), base.generation(), base.weight(),
                base.acquisition(), base.pages(), "FFD700", null, "Long title test", null,
                false, true, "History", false, List.of(), null, null, 0, 1);

        var registries = helper.getLevel().registryAccess();
        ItemStack stack = LoreBookItem.createStack(longDef, registries);

        // Must serialize through ItemStack.CODEC (chunk/player save) without throwing on 32-char WrittenBookContent cap
        Tag saved = ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack)
                .getOrThrow();
        ItemStack fromDisk = ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), saved)
                .getOrThrow();

        helper.assertTrue(longTitle.equals(LoreBookItem.getDisplayTitle(fromDisk)),
                "full >32-char title must survive NBT codec round-trip");
        WrittenBookContent content = fromDisk.get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null && content.title().raw().length() <= 32,
                "WrittenBookContent title must stay within vanilla's 32-char limit");

        // Must also serialize through ItemStack.STREAM_CODEC (network sync) without throwing
        RegistryFriendlyByteBuf netBuf = new RegistryFriendlyByteBuf(
                Unpooled.buffer(), registries, ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(netBuf, stack);
        ItemStack fromNet = ItemStack.STREAM_CODEC.decode(netBuf);

        helper.assertTrue(longTitle.equals(LoreBookItem.getDisplayTitle(fromNet)),
                "full >32-char title must survive network StreamCodec round-trip");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void legacyNeoForge100LoreBookMigratesAndAutoCollects(GameTestHelper helper) {
        LoreBookDefinition def = testBook(LEGACY_BOOK_ID);
        withBook(helper, def, service -> {
            ServerPlayer player = mockPlayer(helper);
            player.getInventory().add(new ItemStack(ModItems.LORE_CODEX.get()));

            // Construct a stack exactly matching NeoForge 1.0.0: WRITTEN_BOOK_CONTENT + 6-field LoreMeta (no fullTitle)
            ItemStack legacyStack = new ItemStack(ModItems.LORE_BOOK.get());
            legacyStack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                    Filterable.passThrough("Legacy 1.0.0 Book"),
                    "Ancient Scribe",
                    0,
                    List.of(Filterable.passThrough(Component.literal("Page one from 1.0.0."))),
                    true
            ));
            legacyStack.set(ModDataComponents.LORE_META.get(), new LoreMeta(
                    LEGACY_BOOK_ID, Optional.of("FFD700"), Optional.empty(),
                    Optional.of("Old book"), Optional.empty(), false,
                    Optional.empty(), true, Optional.empty(), false
            ));

            helper.assertTrue("Legacy 1.0.0 Book".equals(LoreBookItem.getDisplayTitle(legacyStack)),
                    "1.0.0 stack should fall back to WrittenBookContent title");
            helper.assertTrue(legacyStack.getItem().isFoil(legacyStack),
                    "1.0.0 stack should retain enchantment glint");

            Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
            ItemEntity entity = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, legacyStack);
            entity.setNoPickUpDelay();

            ItemEntityPickupEvent.Pre pickup = new ItemEntityPickupEvent.Pre(player, entity);
            NeoForge.EVENT_BUS.post(pickup);

            helper.assertTrue(pickup.canPickup() == TriState.FALSE,
                    "absorbed 1.0.0 book should cancel vanilla pickup via TriState.FALSE");
            helper.assertTrue(entity.isRemoved(), "absorbed 1.0.0 item entity should be discarded");
            helper.assertTrue(service.getTrackingData().hasBook(player.getUUID(), LEGACY_BOOK_ID),
                    "1.0.0 physical book must auto-collect into the Codex");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void removedDefinitionPhysicalBookIsNotDestroyedOnPickup(GameTestHelper helper) {
        requireService(helper);
        ServerPlayer player = mockPlayer(helper);
        player.getInventory().add(new ItemStack(ModItems.LORE_CODEX.get()));

        LoreBookDefinition missingDef = testBook("rpg_lore:gametest_unloaded_removed_book");
        ItemStack stack = LoreBookItem.createStack(missingDef, helper.getLevel().registryAccess());
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        ItemEntity entity = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack);
        entity.setNoPickUpDelay();

        ItemEntityPickupEvent.Pre pickup = new ItemEntityPickupEvent.Pre(player, entity);
        NeoForge.EVENT_BUS.post(pickup);

        helper.assertTrue(!entity.isRemoved(),
                "a physical book whose definition was removed must NOT be destroyed on pickup");
        helper.assertTrue(pickup.canPickup() == TriState.DEFAULT,
                "a missing-definition book should fall through to normal inventory pickup");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void pickupRespectsPickupDelayAndDuplicateLeaveOnGroundMode(GameTestHelper helper) {
        LoreBookDefinition def = testBook(PICKUP_BOOK_ID);
        withBook(helper, def, service -> {
            ServerPlayer player = mockPlayer(helper);
            player.getInventory().add(new ItemStack(ModItems.LORE_CODEX.get()));
            Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));

            // 1. Item with active pickupDelay must NOT be absorbed prematurely
            ItemStack delayedStack = LoreBookItem.createStack(def, helper.getLevel().registryAccess());
            ItemEntity delayed = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, delayedStack);
            delayed.setPickUpDelay(40);
            ItemEntityPickupEvent.Pre delayedEvent = new ItemEntityPickupEvent.Pre(player, delayed);
            NeoForge.EVENT_BUS.post(delayedEvent);
            helper.assertTrue(!delayed.isRemoved(), "pickupDelay > 0 must prevent premature absorption");
            helper.assertTrue(!service.getTrackingData().hasBook(player.getUUID(), PICKUP_BOOK_ID),
                    "book with pickupDelay must not be collected yet");

            // 2. Once delay expires, first pickup collects master
            delayed.setNoPickUpDelay();
            NeoForge.EVENT_BUS.post(new ItemEntityPickupEvent.Pre(player, delayed));
            helper.assertTrue(delayed.isRemoved(), "ready book should be absorbed");
            helper.assertTrue(service.getTrackingData().hasBook(player.getUUID(), PICKUP_BOOK_ID),
                    "first pickup should collect master");

            // 3. Duplicate with leave-on-ground mode ON stays in the world
            service.setDuplicateMode(player, false);
            ItemEntity dup = new ItemEntity(helper.getLevel(), at.x, at.y, at.z,
                    LoreBookItem.createStack(def, helper.getLevel().registryAccess()));
            dup.setNoPickUpDelay();
            ItemEntityPickupEvent.Pre dupEvent = new ItemEntityPickupEvent.Pre(player, dup);
            NeoForge.EVENT_BUS.post(dupEvent);
            helper.assertTrue(dupEvent.canPickup() == TriState.FALSE,
                    "leave-on-ground mode must deny duplicate pickup");
            helper.assertTrue(!dup.isRemoved(), "leave-on-ground mode must leave duplicate in world");
            helper.assertTrue(service.getTrackingData().getCopies(player.getUUID(), PICKUP_BOOK_ID) == 0,
                    "leave-on-ground mode must not bank a spare");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void lecternAndBookshelfIntegrationWorks(GameTestHelper helper) {
        ItemStack bookStack = LoreBookItem.createStack(testBook(TEST_BOOK_ID), helper.getLevel().registryAccess());
        ItemStack codexStack = new ItemStack(ModItems.LORE_CODEX.get());

        helper.assertTrue(bookStack.is(ItemTags.BOOKSHELF_BOOKS),
                "LoreBookItem must be in minecraft:bookshelf_books");
        helper.assertTrue(codexStack.is(ItemTags.BOOKSHELF_BOOKS),
                "LoreCodexItem must be in minecraft:bookshelf_books");
        helper.assertTrue(bookStack.is(ItemTags.LECTERN_BOOKS),
                "LoreBookItem must be in minecraft:lectern_books");
        helper.assertTrue(codexStack.is(ItemTags.LECTERN_BOOKS),
                "LoreCodexItem must be in minecraft:lectern_books");

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.LECTERN);
        BlockPos absPos = helper.absolutePos(pos);
        ServerPlayer player = mockPlayer(helper);

        boolean placed = LecternBlock.tryPlaceBook(
                player, helper.getLevel(), absPos, helper.getLevel().getBlockState(absPos), codexStack.copy());
        helper.assertTrue(placed, "LecternBlock.tryPlaceBook should accept LoreCodexItem");
        BlockEntity be = helper.getBlockEntity(pos);
        helper.assertTrue(be instanceof LecternBlockEntity lbe && lbe.getBook().getItem() instanceof LoreCodexItem,
                "lectern should store the placed LoreCodexItem");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void publicApiAndLoreCollectedEventWorkForEcosystemMods(GameTestHelper helper) {
        LoreBookDefinition def = testBook(API_BOOK_ID);
        withBook(helper, def, service -> {
            ServerPlayer player = mockPlayer(helper);
            AtomicInteger eventCount = new AtomicInteger();
            Consumer<LoreCollectedEvent> listener = ev -> {
                if (ev.getPlayer().getUUID().equals(player.getUUID())
                        && ev.getLoreId().equals(ResourceLocation.parse(API_BOOK_ID))) {
                    eventCount.incrementAndGet();
                }
            };
            NeoForge.EVENT_BUS.addListener(listener);
            try {
                helper.assertTrue(!LoreAcquisitionService.hasCollected(player, API_BOOK_ID),
                        "hasCollected should be false before collection");
                helper.assertTrue(LoreAcquisitionService.grantLore(player, API_BOOK_ID),
                        "grantLore should return true on first collection");
                helper.assertTrue(LoreAcquisitionService.hasCollected(player, API_BOOK_ID),
                        "hasCollected should be true after collection");
                helper.assertTrue(eventCount.get() == 1,
                        "LoreCollectedEvent must fire once on first collection");

                helper.assertTrue(!LoreAcquisitionService.grantLore(player, API_BOOK_ID),
                        "second grantLore should return false");
                helper.assertTrue(eventCount.get() == 1,
                        "LoreCollectedEvent must NOT fire on duplicate collection");
            } finally {
                NeoForge.EVENT_BUS.unregister(listener);
            }
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "curios_check")
    public static void curiosCodexEquipFindAndSoulboundDeathRestore(GameTestHelper helper) {
        boolean expectCurios = Boolean.parseBoolean(
                System.getProperty("rpg_lore.gametest.expectCurios", "false"));
        helper.assertTrue(CuriosCompat.isLoaded() == expectCurios,
                "Curios loaded state (" + CuriosCompat.isLoaded() + ") must match expectCurios=" + expectCurios);

        if (!expectCurios) {
            // Verify safe no-op behavior without Curios installed
            ServerPlayer player = mockPlayer(helper);
            helper.assertTrue(CuriosCompat.findCodexInCurios(player).isEmpty(),
                    "findCodexInCurios must return EMPTY when Curios is absent");
            helper.assertTrue(CuriosCompat.extractCodexFromCurios(player) == null,
                    "extractCodexFromCurios must return null when Curios is absent");
            helper.assertTrue(!CuriosCompat.equipCodexInCurios(player,
                    new ItemStack(ModItems.LORE_CODEX.get()), "codex", 0),
                    "equipCodexInCurios must return false when Curios is absent");
            helper.succeed();
            return;
        }

        ServerLevel level = helper.getLevel();
        UUID uuid = UUID.randomUUID();
        boolean previousKeep = level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, level.getServer());

        try {
            CodexTrackingData data = requireService(helper).getTrackingData();
            ServerPlayer dying = mockPlayer(helper, uuid);
            ItemStack codex = new ItemStack(ModItems.LORE_CODEX.get());

            boolean equipped = CuriosCompat.equipCodexInCurios(dying, codex, "codex", 0);
            helper.assertTrue(equipped, "should equip Lore Codex into the dedicated Curios 'codex' slot");
            helper.assertTrue(!LoreCodexItem.findCodex(dying).isEmpty(),
                    "LoreCodexItem.findCodex must detect Codex worn in Curios slot");

            NeoForge.EVENT_BUS.post(new LivingDeathEvent(dying, dying.damageSources().generic()));
            helper.assertTrue(data.hasStashedCodex(uuid),
                    "death should stash Curios-equipped Codex");
            helper.assertTrue(CuriosCompat.findCodexInCurios(dying).isEmpty(),
                    "stashed Codex should be extracted from dying player's Curios slot");

            ServerPlayer respawned = mockPlayer(helper, uuid);
            NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, dying, true));
            helper.assertTrue(!CuriosCompat.findCodexInCurios(respawned).isEmpty(),
                    "respawned player should have Codex restored into Curios 'codex' slot");
            helper.assertTrue(!data.hasStashedCodex(uuid), "stash should be cleared after restore");
        } finally {
            level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(previousKeep, level.getServer());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void multiplayerCollectionsAndCopyLimitsAreIsolatedPerPlayer(GameTestHelper helper) {
        String id = "rpg_lore:gametest_multiplayer_book";
        LoreBookDefinition def = testBook(id);
        requireTrackingData(helper);
        withBook(helper, def, service -> {
            ServerPlayer alice = mockPlayer(helper);
            ServerPlayer bob = mockPlayer(helper);
            CodexTrackingData data = service.getTrackingData();

            // Simultaneous collection, favorites, spares, duplicate mode, and tracking caps
            service.collectBook(alice, id);
            service.bankDuplicate(alice, id);
            service.setFavorite(alice, id, true);
            service.setDuplicateMode(alice, false);
            LoreBookRegistry.recordPlayerReceived(alice.getUUID(), id);

            helper.assertTrue(!data.hasBook(bob.getUUID(), id), "Bob must not inherit Alice's collection");
            helper.assertTrue(data.getCopies(bob.getUUID(), id) == 0, "Bob must not inherit Alice's spares");
            helper.assertTrue(!data.isPreventDuplicates(bob.getUUID()), "Bob must not inherit Alice's duplicate mode");
            helper.assertTrue(LoreBookRegistry.canPlayerReceive(bob.getUUID(), id, 1),
                    "Bob's copy limit must be independent of Alice");
            helper.assertTrue(!LoreBookRegistry.canPlayerReceive(alice.getUUID(), id, 1),
                    "Alice's copy limit must be enforced");

            service.collectBook(bob, id);
            service.resetPlayer(alice);

            helper.assertTrue(!data.hasBook(alice.getUUID(), id), "Alice should be reset");
            helper.assertTrue(data.hasBook(bob.getUUID(), id), "Resetting Alice must not affect Bob");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "packet_security")
    public static void serverboundPacketsEnforceServerAuthoritativeRules(GameTestHelper helper) {
        String id = "rpg_lore:gametest_packet_sec_book";
        withBook(helper, testBook(id), service -> {
            ServerPlayer player = mockPlayer(helper);
            UUID uuid = player.getUUID();
            CodexTrackingData data = service.getTrackingData();

            net.neoforged.neoforge.network.handling.IPayloadContext fakeCtx =
                    (net.neoforged.neoforge.network.handling.IPayloadContext) java.lang.reflect.Proxy.newProxyInstance(
                            RpgLoreGameTests.class.getClassLoader(),
                            new Class<?>[]{net.neoforged.neoforge.network.handling.IPayloadContext.class},
                            (proxy, method, args) -> "player".equals(method.getName()) ? player : null);

            // Uncollected book cannot be read, favorited, or copied via forged packets
            ServerboundCodexOpenBookPacket.handle(new ServerboundCodexOpenBookPacket(id), fakeCtx);
            ServerboundCodexSetFavoritePacket.handle(new ServerboundCodexSetFavoritePacket(id, true), fakeCtx);
            ServerboundCodexCopyBookPacket.handle(new ServerboundCodexCopyBookPacket(id), fakeCtx);

            helper.assertTrue(!data.hasBook(uuid, id), "forged packets must never unlock a book");
            helper.assertTrue(!data.isRead(uuid, id), "forged open packet must not mark uncollected book read");
            helper.assertTrue(!data.isFavorite(uuid, id), "forged favorite packet must not favorite uncollected book");

            // Keybind packet without carrying a Codex must not grant or fail
            ServerboundOpenCodexPacket.handle(ServerboundOpenCodexPacket.INSTANCE, fakeCtx);
            helper.assertTrue(countCodexes(player) == 0, "open-codex packet must not mint a Codex");

            // When allowDuplicatePrevention=false, forged mode packet must be ignored
            boolean prevAllowDup = ServerConfig.CODEX_ALLOW_DUPLICATE_PREVENTION.get();
            ServerConfig.CODEX_ALLOW_DUPLICATE_PREVENTION.set(false);
            try {
                ServerboundCodexSetDuplicateModePacket.handle(
                        new ServerboundCodexSetDuplicateModePacket(false), fakeCtx);
                helper.assertTrue(!data.isPreventDuplicates(uuid),
                        "duplicate mode packet must be ignored when allowDuplicatePrevention=false");
            } finally {
                ServerConfig.CODEX_ALLOW_DUPLICATE_PREVENTION.set(prevAllowDup);
            }

            // Valid collected book: favorite & read succeed through serverbound handlers
            service.collectBook(player, id);
            ServerboundCodexSetFavoritePacket.handle(new ServerboundCodexSetFavoritePacket(id, true), fakeCtx);
            ServerboundCodexOpenBookPacket.handle(new ServerboundCodexOpenBookPacket(id), fakeCtx);
            helper.assertTrue(data.isFavorite(uuid, id), "legitimate favorite packet should apply");
            helper.assertTrue(data.isRead(uuid, id), "legitimate open packet should mark read");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void commandsExecuteCleanlyAgainstServerDispatcher(GameTestHelper helper) {
        String id = "rpg_lore:gametest_cmd_book";
        withBook(helper, testBook(id), service -> {
            MinecraftServer server = helper.getLevel().getServer();
            CommandSourceStack opSource = server.createCommandSourceStack().withPermission(2);
            var dispatcher = server.getCommands().getDispatcher();
            try {
                int listCount = dispatcher.execute("rpglore list", opSource);
                helper.assertTrue(listCount >= 1, "/rpglore list should report loaded books");

                int valResult = dispatcher.execute("rpglore validate", opSource);
                helper.assertTrue(valResult == 1, "/rpglore validate should succeed");

                ServerPlayer player = mockPlayer(helper);
                CommandSourceStack playerSource = player.createCommandSourceStack().withPermission(0);
                service.collectBook(player, id);
                int collCount = dispatcher.execute("rpglore collection", playerSource);
                helper.assertTrue(collCount == 1,
                        "/rpglore collection (perm 0) should report 1 collected book, got " + collCount);
            } catch (Exception e) {
                throw new RuntimeException("Command execution failed", e);
            }
        });
        helper.succeed();
    }

    // --- Harness ---

    private static void withTestBook(GameTestHelper helper, Consumer<CodexService> body) {
        withBook(helper, testBook(TEST_BOOK_ID), body);
    }

    private static void withBook(GameTestHelper helper, LoreBookDefinition book,
                                 Consumer<CodexService> body) {
        Map<String, LoreBookDefinition> previous = installBook(book);
        try {
            body.accept(requireService(helper));
        } finally {
            LoreBookRegistry.setBooks(previous);
        }
    }

    static Map<String, LoreBookDefinition> installBook(LoreBookDefinition book) {
        Map<String, LoreBookDefinition> previous = new HashMap<>();
        for (LoreBookDefinition def : LoreBookRegistry.getAllBooks()) {
            previous.put(def.id(), def);
        }

        Map<String, LoreBookDefinition> withTest = new HashMap<>(previous);
        withTest.put(book.id(), book);
        LoreBookRegistry.setBooks(withTest);
        return previous;
    }

    static LoreBookDefinition bookWith(String id, AcquisitionRule extra) {
        LoreBookDefinition base = testBook(id);
        List<AcquisitionRule> rules = new ArrayList<>(base.acquisition());
        rules.add(extra);
        return withRules(base, List.copyOf(rules), base.codexExclude());
    }

    static LoreBookDefinition bookWithOnly(String id, AcquisitionRule only) {
        return withRules(testBook(id), List.of(only), false);
    }

    static LoreBookDefinition codexExcluded(LoreBookDefinition base) {
        return withRules(base, base.acquisition(), true);
    }

    private static LoreBookDefinition withRules(LoreBookDefinition base, List<AcquisitionRule> rules,
                                                boolean codexExclude) {
        return new LoreBookDefinition(base.id(), base.title(), base.author(), base.generation(),
                base.weight(), rules, base.pages(), base.titleColor(), base.authorColor(),
                base.description(), base.descriptionColor(), base.hideGeneration(), base.showGlint(),
                base.category(), codexExclude, base.tags(), base.discoveryHint(),
                base.series(), base.seriesOrder(), base.formatVersion());
    }

    private static AdvancementHolder anyAdvancement(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        AdvancementHolder advancement = server.getAdvancements()
                .get(ResourceLocation.withDefaultNamespace("story/root"));
        if (advancement == null) {
            advancement = server.getAdvancements().getAllAdvancements().stream().findFirst().orElse(null);
        }
        helper.assertTrue(advancement != null, "the gametest server loaded no advancements at all");
        return advancement;
    }

    @Nullable
    static String loreIdOf(ItemStack stack) {
        return LoreBookItem.getLoreId(stack);
    }

    private static int takeDroppedBooks(GameTestHelper helper, String bookId) {
        int count = 0;
        for (ItemEntity entity : helper.getLevel()
                .getEntitiesOfClass(ItemEntity.class, testBounds(helper))) {
            if (bookId.equals(loreIdOf(entity.getItem()))) {
                count++;
                entity.discard();
            }
        }
        return count;
    }

    private static int countCodexes(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof LoreCodexItem) count++;
        }
        return count;
    }

    private static int takeDroppedCodexes(GameTestHelper helper) {
        int count = 0;
        for (ItemEntity entity : helper.getLevel()
                .getEntitiesOfClass(ItemEntity.class, testBounds(helper))) {
            if (entity.getItem().getItem() instanceof LoreCodexItem) {
                count++;
                entity.discard();
            }
        }
        return count;
    }

    static void requireTrackingData(GameTestHelper helper) {
        LoreTrackingData data = LoreBookRegistry.getTrackingData();
        if (data == null) {
            LoreBookRegistry.setTrackingData(
                    LoreTrackingData.getOrCreate(helper.getLevel().getServer().overworld()));
        }
    }

    static ServerPlayer mockPlayer(GameTestHelper helper) {
        return mockPlayer(helper, UUID.randomUUID());
    }

    static ServerPlayer mockPlayer(GameTestHelper helper, UUID uuid) {
        MinecraftServer server = helper.getLevel().getServer();
        GameProfile profile = new GameProfile(uuid, "rpg-lore-gametest");
        ServerPlayer player = new ServerPlayer(
                server,
                helper.getLevel(),
                profile,
                ClientInformation.createDefault());
        CommonListenerCookie cookie = new CommonListenerCookie(
                profile, 0, ClientInformation.createDefault(), false, ConnectionType.NEOFORGE);
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player, cookie);
        Vec3 centre = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(centre.x, centre.y, centre.z, 0.0F, 0.0F);
        return player;
    }

    static AABB testBounds(GameTestHelper helper) {
        BlockPos min = helper.absolutePos(new BlockPos(0, 0, 0));
        BlockPos max = helper.absolutePos(new BlockPos(3, 3, 3));
        return AABB.encapsulatingFullBlocks(min, max).inflate(2.0);
    }

    static CodexService requireService(GameTestHelper helper) {
        CodexService service = CodexService.get();
        if (service != null) return service;

        MinecraftServer server = helper.getLevel().getServer();
        CodexTrackingData data = CodexTrackingData.getOrCreate(server.overworld());
        CodexTrackingData.setInstance(data);
        CodexService.init(data);
        return CodexService.get();
    }

    static LoreBookDefinition testBook(String id) {
        return new LoreBookDefinition(
                id,
                "GameTest Book",
                "GameTest",
                0,
                1.0,
                List.of(new AcquisitionRule.EntityDropAcquisition(DropCondition.defaultCondition())),
                List.of("{\"text\":\"A single page.\"}"),
                null,
                null,
                null,
                null,
                false,
                true,
                null,
                false,
                List.of(),
                null,
                null,
                0,
                LoreBookParser.SUPPORTED_FORMAT_VERSION
        );
    }

    private RpgLoreGameTests() {}
}
