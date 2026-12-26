package com.rpglore.lore;

import com.rpglore.codex.CodexService;
import com.rpglore.client.LoreCodexClientHelper;
import com.rpglore.codex.LoreCodexItem;
import com.rpglore.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Lectern integration for {@link LoreBookItem} and {@link LoreCodexItem}.
 *
 * <p>In Minecraft 1.21.1, placement onto empty lecterns is handled natively via the
 * vanilla {@code minecraft:lectern_books} item tag (containing both {@code rpg_lore:lore_book}
 * and {@code rpg_lore:lore_codex}).
 *
 * <p>For {@link LoreBookItem}, vanilla's lectern screen reads {@code WRITTEN_BOOK_CONTENT}
 * cleanly (including books whose full title exceeds 32 characters, because {@code LoreBookItem}
 * stores a <=32-char title in {@code WRITTEN_BOOK_CONTENT} and the full title in {@code LoreMeta}).
 *
 * <p>For {@link LoreCodexItem}, the item has no written book pages, so right-clicking a
 * Codex-holding lectern intercepts the interaction and opens the player's own synced Codex GUI.
 */
public final class LoreBookLecternHandler {

    private LoreBookLecternHandler() {}

    @SubscribeEvent
    public static void onLecternReadCodex(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.LECTERN)) return;
        if (!state.getValue(LecternBlock.HAS_BOOK)) return;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof LecternBlockEntity lbe)) return;
        if (!(lbe.getBook().getItem() instanceof LoreCodexItem)) return;

        Player player = event.getEntity();
        if (player.isSpectator()) return;

        if (!level.isClientSide) {
            if (!ServerConfig.CODEX_ENABLED.get()) {
                player.displayClientMessage(
                        Component.translatable("rpg_lore.codex.disabled"), false);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                CodexService service = CodexService.get();
                if (service != null) {
                    service.resyncPlayer(serverPlayer);
                }
            }
        } else if (FMLEnvironment.dist.isClient()) {
            LoreCodexClientHelper.openCodexScreen();
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
