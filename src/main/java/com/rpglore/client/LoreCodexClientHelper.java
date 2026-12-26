package com.rpglore.client;

import com.rpglore.codex.CodexCatalogEntry;
import com.rpglore.codex.CodexEntryView;
import com.rpglore.codex.CodexPlayerState;
import com.rpglore.codex.CodexViewState;
import com.rpglore.codex.LoreCodexItem;

import com.rpglore.config.ClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-only helper for the Lore Codex.
 * Kept in a separate class so that {@link LoreCodexItem} can load on a dedicated server
 * without pulling in client-only classes.
 */
@OnlyIn(Dist.CLIENT)
public final class LoreCodexClientHelper {

    private static int catalogRevision = 0;
    private static List<CodexCatalogEntry> catalog = List.of();
    private static CodexPlayerState playerState = CodexPlayerState.empty();

    @Nullable
    private static LoreCodexScreen.CodexScreenData cachedData;

    private static CodexViewState lastViewState = CodexViewState.DEFAULT;

    public static void openCodexScreen() {
        LoreCodexScreen.CodexScreenData data = cachedData != null
                ? cachedData
                : LoreCodexScreen.CodexScreenData.empty();
        Minecraft.getInstance().setScreen(new LoreCodexScreen(data, viewStateForOpen()));
    }

    public static void saveViewState(CodexViewState state) {
        lastViewState = state;
    }

    private static CodexViewState viewStateForOpen() {
        if (ClientConfig.SPEC.isLoaded() && ClientConfig.CODEX_REMEMBER_SEARCH.get()) {
            return lastViewState;
        }
        return lastViewState.withQuery("");
    }

    public static void updateCatalog(int revision, List<CodexCatalogEntry> entries) {
        catalogRevision = revision;
        catalog = entries;
        rebuildScreenData();
    }

    public static void updatePlayerState(CodexPlayerState state) {
        playerState = state;
        rebuildScreenData();
    }

    private static void rebuildScreenData() {
        Map<String, CodexPlayerState.Entry> byId = new HashMap<>();
        for (CodexPlayerState.Entry entry : playerState.entries()) {
            byId.put(entry.id(), entry);
        }

        List<CodexEntryView> views = new ArrayList<>(catalog.size());
        int collectedCount = 0;
        for (CodexCatalogEntry entry : catalog) {
            CodexPlayerState.Entry state = byId.get(entry.id());
            boolean collected = state != null;
            if (collected) collectedCount++;
            views.add(CodexEntryView.of(
                    entry,
                    collected,
                    collected && state.read(),
                    collected && state.favorite(),
                    collected ? state.spares() : 0,
                    collected ? state.discoveredAt() : 0L));
        }

        views.sort(Comparator.comparing((CodexEntryView v) -> !v.collected())
                .thenComparing(CodexEntryView::title)
                .thenComparing(CodexEntryView::id));

        LoreCodexScreen.CodexScreenData data = new LoreCodexScreen.CodexScreenData(
                views,
                !playerState.storeDuplicatesAsSpares(),
                collectedCount,
                views.size(),
                playerState.allowCopy(),
                playerState.allowDuplicatePrevention(),
                playerState.revealUncollectedNames()
        );

        cachedData = data;
        if (Minecraft.getInstance().screen instanceof LoreCodexScreen screen) {
            screen.refreshData(data);
        }
    }

    public static boolean allowRunCommandClicks() {
        return playerState.allowRunCommandClicks();
    }

    public static int getCatalogRevision() {
        return catalogRevision;
    }

    public static void showCollectionEvent(String bookTitle, boolean duplicate) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (!ClientConfig.SPEC.isLoaded() || ClientConfig.CODEX_SHOW_NOTIFICATION.get()) {
            String key = duplicate ? "rpg_lore.codex.duplicate_stored" : "rpg_lore.codex.collected";
            mc.player.displayClientMessage(
                    Component.translatable(key,
                            Component.literal(bookTitle).withStyle(ChatFormatting.GOLD)),
                    true);
        }

        if (!ClientConfig.SPEC.isLoaded() || ClientConfig.CODEX_PLAY_SOUND.get()) {
            float pitch = duplicate ? 0.8f : 1.2f;
            mc.player.level().playLocalSound(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS,
                    0.5f, pitch, false);
        }
    }

    public static void openBookFromCodex(ItemStack bookStack) {
        Minecraft mc = Minecraft.getInstance();
        Screen parentScreen = mc.screen;
        mc.setScreen(new LoreBookScreen(bookStack) {
            @Override
            public void onClose() {
                if (parentScreen instanceof LoreCodexScreen) {
                    openCodexScreen();
                } else {
                    mc.setScreen(parentScreen);
                }
            }
        });
    }

    private LoreCodexClientHelper() {}
}
