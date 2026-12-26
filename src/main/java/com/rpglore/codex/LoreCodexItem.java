package com.rpglore.codex;

import com.rpglore.client.LoreCodexClientHelper;
import com.rpglore.compat.CuriosCompat;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.config.ServerConfig;
import com.rpglore.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class LoreCodexItem extends Item {

    public LoreCodexItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(
                Style.EMPTY.withBold(true).withColor(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!ServerConfig.CODEX_ENABLED.get()) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("rpg_lore.codex.disabled"), false);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            CodexService service = CodexService.get();
            if (service != null) {
                service.resyncPlayer(serverPlayer);
            }
        }

        if (level.isClientSide && FMLEnvironment.dist.isClient()) {
            LoreCodexClientHelper.openCodexScreen();
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        CodexSummary summary = stack.get(ModDataComponents.CODEX_SUMMARY.get());
        if (summary != null) {
            tooltip.add(Component.translatable("rpg_lore.codex.tooltip.collected",
                            summary.collectedCount(), summary.totalCount())
                    .withStyle(ChatFormatting.GRAY));

            if (summary.preventDuplicates()) {
                tooltip.add(Component.translatable("rpg_lore.codex.tooltip.duplicates_blocked")
                        .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
            }
        }

        tooltip.add(Component.literal("----------").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("rpg_lore.codex.tooltip.description")
                .withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
        tooltip.add(Component.translatable("rpg_lore.codex.tooltip.hint")
                .withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
    }

    /**
     * Syncs the Codex item's cached {@link CodexSummary} DataComponent from server-side
     * tracking data.
     */
    public static void syncItemSummary(ItemStack codexStack, CodexTrackingData data, UUID playerUuid) {
        Set<String> collected = data.getCollectedBooks(playerUuid);
        Set<String> eligibleIds = LoreBookRegistry.getCodexEligibleIds();

        int collectedEligible = 0;
        for (String id : collected) {
            if (eligibleIds.contains(id)) collectedEligible++;
        }

        codexStack.set(ModDataComponents.CODEX_SUMMARY.get(),
                new CodexSummary(collectedEligible, eligibleIds.size(), data.isPreventDuplicates(playerUuid)));
    }

    /**
     * Finds the player's Codex in their inventory or Curios slots.
     */
    public static ItemStack findCodex(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof LoreCodexItem) {
                return stack;
            }
        }
        if (CuriosCompat.isLoaded()) {
            ItemStack curioCodex = CuriosCompat.findCodexInCurios(player);
            if (!curioCodex.isEmpty()) {
                return curioCodex;
            }
        }
        return ItemStack.EMPTY;
    }
}
