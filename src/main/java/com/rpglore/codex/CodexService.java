package com.rpglore.codex;

import com.rpglore.RpgLoreMod;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.config.ServerConfig;
import com.rpglore.data.LoreTrackingData;
import com.rpglore.lore.LoreBookDefinition;
import com.rpglore.lore.LoreBookItem;
import com.rpglore.network.ClientboundCodexCatalogPacket;
import com.rpglore.network.ClientboundCodexPlayerStatePacket;
import com.rpglore.network.ModNetwork;
import com.rpglore.registry.ModItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Centralizes all Codex state mutations. Every method that changes Codex state
 * atomically updates: SavedData -> item DataComponent cache -> client sync payload.
 * This eliminates drift between the three state locations.
 *
 * <p><b>Threading:</b> all mutations run on the server main thread.
 */
public final class CodexService {

    @Nullable
    private static volatile CodexService instance;

    private final CodexTrackingData codexData;

    /**
     * Last catalog revision each online player was sent. Lets duplicate banking (and
     * every other player-state change) skip resending the whole book list.
     */
    private final Map<UUID, Integer> lastSentRevision = new HashMap<>();

    private CodexService(CodexTrackingData codexData) {
        this.codexData = codexData;
    }

    public static void init(CodexTrackingData codexData) {
        instance = new CodexService(codexData);
    }

    public static void clear() {
        CodexService current = instance;
        if (current != null) current.lastSentRevision.clear();
        instance = null;
    }

    @Nullable
    public static CodexService get() {
        return instance;
    }

    public CodexTrackingData getTrackingData() {
        return codexData;
    }

    // --- Mutations ---

    public boolean collectBook(ServerPlayer player, String bookId) {
        boolean added = codexData.addBook(player.getUUID(), bookId, player.level().getGameTime());
        if (added) {
            syncAll(player, !ServerConfig.CODEX_REVEAL_UNCOLLECTED_NAMES.get());
        }
        return added;
    }

    public boolean markRead(ServerPlayer player, String bookId) {
        boolean changed = codexData.markRead(player.getUUID(), bookId);
        if (changed) {
            syncAll(player, false);
        }
        return changed;
    }

    public boolean setFavorite(ServerPlayer player, String bookId, boolean favorite) {
        boolean changed = codexData.setFavorite(player.getUUID(), bookId, favorite);
        if (changed) {
            syncAll(player, false);
        }
        return changed;
    }

    public void bankDuplicate(ServerPlayer player, String bookId) {
        codexData.addCopy(player.getUUID(), bookId);
        syncAll(player, false);
    }

    /** Outcome of an extraction attempt. */
    public enum ExtractResult { SUCCESS, NO_COPIES, INVENTORY_FULL, DISABLED, INVALID }

    /**
     * Extracts one banked spare copy of a book into the player's inventory as a
     * physical book. Consumes a spare from the bank (the master copy is never
     * extractable) and resyncs so the UI reflects the new count.
     */
    public ExtractResult extractCopy(ServerPlayer player, String bookId) {
        if (!ServerConfig.CODEX_ENABLED.get() || !ServerConfig.CODEX_ALLOW_COPY.get()) {
            return ExtractResult.DISABLED;
        }

        UUID uuid = player.getUUID();
        if (!codexData.hasBook(uuid, bookId)) return ExtractResult.INVALID;

        Optional<LoreBookDefinition> optDef = LoreBookRegistry.getById(bookId);
        if (optDef.isEmpty()) return ExtractResult.INVALID;

        // Reject if inventory is full to avoid unpickable dropped copies
        if (player.getInventory().getFreeSlot() == -1) return ExtractResult.INVENTORY_FULL;

        // Draw down the spare bank; nothing to extract if empty
        if (!codexData.consumeCopy(uuid, bookId)) return ExtractResult.NO_COPIES;

        // Create a physical copy with generation incremented (capped at 3)
        LoreBookDefinition def = optDef.get();
        int newGen = Math.min(def.generation() + 1, 3);
        ItemStack copy = LoreBookItem.createStack(def, player.registryAccess(), newGen);

        player.getInventory().add(copy);

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.5f, 1.0f);

        syncAll(player, false);
        return ExtractResult.SUCCESS;
    }

    public boolean removeBook(ServerPlayer player, String bookId) {
        boolean removed = codexData.removeBook(player.getUUID(), bookId);
        if (removed) {
            syncAll(player, !ServerConfig.CODEX_REVEAL_UNCOLLECTED_NAMES.get());
        }
        return removed;
    }

    public void resetPlayer(ServerPlayer player) {
        codexData.clearPlayer(player.getUUID());
        syncAll(player, !ServerConfig.CODEX_REVEAL_UNCOLLECTED_NAMES.get());
    }

    public void setDuplicateMode(ServerPlayer player, boolean storeAsSpare) {
        codexData.setPreventDuplicates(player.getUUID(), !storeAsSpare);
        syncAll(player, false);
    }

    public void forgetPlayer(UUID uuid) {
        lastSentRevision.remove(uuid);
    }

    /**
     * Grants a Codex item to a player. Handles full inventory by spawning an ItemEntity
     * directly at the player's feet (bypassing {@code Player.drop}, which triggers the
     * soul-bound {@code ItemTossEvent} guard).
     *
     * @return true if the Codex was delivered
     */
    public boolean grantCodex(ServerPlayer player) {
        UUID uuid = player.getUUID();

        if (codexData.hasEverReceivedCodex(uuid)) return false;

        if (!LoreCodexItem.findCodex(player).isEmpty()) {
            codexData.markCodexGranted(uuid);
            return false;
        }

        ItemStack codex = new ItemStack(ModItems.LORE_CODEX.get());
        LoreCodexItem.syncItemSummary(codex, codexData, uuid);

        if (!player.getInventory().add(codex)) {
            ItemEntity drop = new ItemEntity(player.level(),
                    player.getX(), player.getY(), player.getZ(), codex);
            drop.setNoPickUpDelay();
            drop.setThrower(player);
            player.level().addFreshEntity(drop);
            RpgLoreMod.LOGGER.info("Dropped the Codex for {} at their feet — inventory was full",
                    player.getName().getString());
        }

        codexData.markCodexGranted(uuid);
        return true;
    }

    /**
     * Prunes stale entries from both tracking systems and resyncs affected online players.
     */
    public void pruneAndResync(MinecraftServer server) {
        Set<UUID> pruned = new HashSet<>();

        LoreTrackingData trackingData = LoreBookRegistry.getTrackingData();
        if (trackingData != null) {
            pruned.addAll(trackingData.pruneStaleEntries(LoreBookRegistry.getAllBookIds()));
        }
        pruned.addAll(codexData.pruneStaleEntries(LoreBookRegistry.getCodexEligibleIds()));

        int revision = LoreBookRegistry.getRevision();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID uuid = player.getUUID();
            Integer lastSent = lastSentRevision.get(uuid);
            if (pruned.contains(uuid) || lastSent == null || lastSent != revision) {
                resyncPlayer(player);
            }
        }
    }

    public void resyncPlayer(ServerPlayer player) {
        syncAll(player, true);
    }

    // --- Private ---

    private void syncAll(ServerPlayer player, boolean catalogChanged) {
        UUID uuid = player.getUUID();

        ItemStack codexStack = LoreCodexItem.findCodex(player);
        if (!codexStack.isEmpty()) {
            LoreCodexItem.syncItemSummary(codexStack, codexData, uuid);
        }

        int revision = LoreBookRegistry.getRevision();
        Integer lastSent = lastSentRevision.get(uuid);
        if (catalogChanged || lastSent == null || lastSent != revision) {
            ModNetwork.sendToPlayer(
                    new ClientboundCodexCatalogPacket(revision, buildCatalogFor(player)), player);
            lastSentRevision.put(uuid, revision);
        }

        ModNetwork.sendToPlayer(
                new ClientboundCodexPlayerStatePacket(buildPlayerState(player, revision)), player);
    }

    private List<CodexCatalogEntry> buildCatalogFor(ServerPlayer player) {
        UUID uuid = player.getUUID();
        boolean reveal = ServerConfig.CODEX_REVEAL_UNCOLLECTED_NAMES.get();
        boolean hints = ServerConfig.CODEX_ENABLE_DISCOVERY_HINTS.get();

        Set<String> eligibleIds = new TreeSet<>(LoreBookRegistry.getCodexEligibleIds());
        List<CodexCatalogEntry> catalog = new ArrayList<>(eligibleIds.size());

        for (String id : eligibleIds) {
            Optional<LoreBookDefinition> optDef = LoreBookRegistry.getById(id);
            if (optDef.isEmpty()) continue;
            LoreBookDefinition def = optDef.get();

            String hint = hints ? def.discoveryHint() : null;
            if (!reveal && !codexData.hasBook(uuid, id)) {
                catalog.add(CodexCatalogEntry.redacted(id, def.category(), hint, def.seriesOrder()));
            } else {
                catalog.add(CodexCatalogEntry.of(def, hint));
            }
        }
        return catalog;
    }

    private CodexPlayerState buildPlayerState(ServerPlayer player, int revision) {
        UUID uuid = player.getUUID();
        Set<String> eligibleIds = LoreBookRegistry.getCodexEligibleIds();

        List<CodexPlayerState.Entry> entries = new ArrayList<>();
        for (String id : new TreeSet<>(codexData.getCollectedBooks(uuid))) {
            if (!eligibleIds.contains(id)) continue;
            byte flags = CodexPlayerState.Entry.packFlags(
                    codexData.isRead(uuid, id), codexData.isFavorite(uuid, id));
            entries.add(new CodexPlayerState.Entry(
                    id, flags, codexData.getCopies(uuid, id), codexData.getDiscoveredAt(uuid, id)));
        }

        return new CodexPlayerState(
                revision,
                entries,
                !codexData.isPreventDuplicates(uuid),
                ServerConfig.CODEX_ALLOW_COPY.get(),
                ServerConfig.CODEX_ALLOW_DUPLICATE_PREVENTION.get(),
                ServerConfig.CODEX_REVEAL_UNCOLLECTED_NAMES.get(),
                ServerConfig.READER_ALLOW_RUN_COMMAND_CLICKS.get()
        );
    }
}
