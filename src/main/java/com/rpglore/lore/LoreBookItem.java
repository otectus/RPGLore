package com.rpglore.lore;

import com.rpglore.client.LoreBookClientHelper;
import com.rpglore.codex.CodexService;
import com.rpglore.config.ClientConfig;
import com.rpglore.registry.ModDataComponents;
import com.rpglore.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LoreBookItem extends WrittenBookItem {

    private static final String TOOLTIP_SEPARATOR = "----------";

    public LoreBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        LoreMeta meta = stack.get(ModDataComponents.LORE_META.get());
        if (meta != null) {
            return meta.showGlint();
        }
        WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (content != null && !content.pages().isEmpty()) {
            return true;
        }
        // Blank template books (/give rpg_lore:lore_book with no components) do not glint
        return false;
    }

    /**
     * Override use() to open our custom {@link LoreBookScreen} directly on the client
     * (bypassing vanilla's hardcoded {@code Items.WRITTEN_BOOK} checks) while resolving
     * page components and recording Codex read state on the server.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);

        if (content == null || content.pages().isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide) {
            if (FMLEnvironment.dist.isClient()) {
                LoreBookClientHelper.openBookScreen(stack);
            }
        } else if (player instanceof ServerPlayer serverPlayer) {
            WrittenBookItem.resolveBookComponents(stack, serverPlayer.createCommandSourceStack(), serverPlayer);
            serverPlayer.containerMenu.broadcastChanges();

            // Opening a collected book marks it read in the Codex. No-op for ids the
            // player has not collected, and only syncs when the flag actually changed.
            String loreId = getLoreId(stack);
            if (loreId != null && !loreId.isEmpty() && CodexService.get() != null) {
                CodexService.get().markRead(serverPlayer, loreId);
            }
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Uses the full book title (supporting >32 character titles via {@link LoreMeta#fullTitle},
     * falling back to {@link WrittenBookContent#title} for NeoForge 1.0.0 stacks) with bold
     * custom styling.
     */
    @Override
    public Component getName(ItemStack stack) {
        String title = getDisplayTitle(stack);
        if (!title.isEmpty()) {
            LoreMeta meta = stack.get(ModDataComponents.LORE_META.get());
            Style titleStyle = Style.EMPTY.withBold(true);
            if (meta != null && meta.titleColor().isPresent()) {
                titleStyle = titleStyle.withColor(parseHexColor(meta.titleColor().get(), ChatFormatting.YELLOW));
            } else {
                titleStyle = titleStyle.withColor(ChatFormatting.YELLOW);
            }
            return Component.literal(title).withStyle(titleStyle);
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        LoreMeta meta = stack.get(ModDataComponents.LORE_META.get());
        if (content == null && meta == null) return;

        // --- Author (bold, colored) ---
        String author = content != null ? content.author() : "";
        if (!author.isEmpty()) {
            Style authorStyle = Style.EMPTY.withBold(true);
            if (meta != null && meta.authorColor().isPresent()) {
                authorStyle = authorStyle.withColor(parseHexColor(meta.authorColor().get(), ChatFormatting.GRAY));
            } else {
                authorStyle = authorStyle.withColor(ChatFormatting.GRAY);
            }
            tooltip.add(Component.translatable("book.byAuthor", author).withStyle(authorStyle));
        }

        // --- Generation (italic; gold for Original, dark gray for copies) ---
        boolean hideGeneration = meta != null && meta.hideGeneration();
        if (!hideGeneration && content != null) {
            int generation = content.generation();
            if (generation >= 0 && generation <= 3) {
                Component genLabel = Component.translatable("book.generation." + generation);
                if (generation == 0) {
                    tooltip.add(genLabel.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
                } else {
                    tooltip.add(genLabel.copy().withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
                }
            }
        }

        // --- Description (separator + italic, colored) ---
        if (meta != null && meta.description().isPresent() && !meta.description().get().isEmpty()) {
            tooltip.add(Component.literal(TOOLTIP_SEPARATOR).withStyle(ChatFormatting.DARK_GRAY));

            Style descStyle = Style.EMPTY.withItalic(true);
            if (meta.descriptionColor().isPresent()) {
                descStyle = descStyle.withColor(parseHexColor(meta.descriptionColor().get(), ChatFormatting.AQUA));
            } else {
                descStyle = descStyle.withColor(ChatFormatting.AQUA);
            }
            tooltip.add(Component.literal(meta.description().get()).withStyle(descStyle));
        }

        // --- Lore ID (debug/pack-author feature) ---
        if (ClientConfig.SPEC.isLoaded() && ClientConfig.SHOW_LORE_ID_IN_TOOLTIP.get()) {
            String loreId = getLoreId(stack);
            if (loreId != null && !loreId.isEmpty()) {
                tooltip.add(Component.empty());
                tooltip.add(Component.literal(loreId).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        }
    }

    /**
     * Returns the book's full display title, preferring {@link LoreMeta#fullTitle()} (which
     * preserves titles longer than vanilla's 32-character {@link WrittenBookContent} codec
     * limit) and falling back to {@link WrittenBookContent#title()} for 1.0.0 stacks.
     */
    public static String getDisplayTitle(ItemStack stack) {
        LoreMeta meta = stack.get(ModDataComponents.LORE_META.get());
        if (meta != null && meta.fullTitle().isPresent() && !meta.fullTitle().get().isEmpty()) {
            return meta.fullTitle().get();
        }
        WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (content != null) {
            String raw = content.title().raw();
            if (!raw.isEmpty()) return raw;
        }
        return "";
    }

    /**
     * Extracts the book's {@code lore_id} from {@code rpg_lore:lore_meta}, with a fallback
     * to {@code minecraft:custom_data} for stacks crafted via legacy NBT commands.
     */
    @Nullable
    public static String getLoreId(ItemStack stack) {
        LoreMeta meta = stack.get(ModDataComponents.LORE_META.get());
        if (meta != null) {
            return meta.loreId();
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("lore_id", Tag.TAG_STRING)) {
                return tag.getString("lore_id");
            }
        }
        return null;
    }

    /**
     * Returns whether this physical stack is marked {@code codex_exclude}.
     */
    public static boolean isCodexExcluded(ItemStack stack) {
        LoreMeta meta = stack.get(ModDataComponents.LORE_META.get());
        if (meta != null) {
            return meta.codexExclude();
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            return customData.copyTag().getBoolean("lore_codex_exclude");
        }
        return false;
    }

    private static TextColor parseHexColor(String hex, ChatFormatting fallback) {
        try {
            return TextColor.fromRgb(Integer.parseInt(hex, 16));
        } catch (NumberFormatException e) {
            return TextColor.fromLegacyFormat(fallback);
        }
    }

    /**
     * Vanilla's {@link WrittenBookContent#CODEC} and {@link WrittenBookContent#STREAM_CODEC}
     * hard-cap titles at 32 characters (throwing on save/sync if exceeded). Truncating the
     * vanilla field while preserving the full title in {@link LoreMeta#fullTitle()} guarantees
     * long lore titles survive chunk saves, network sync, and vanilla lectern rendering.
     */
    public static String truncateForWrittenBook(String title) {
        if (title == null) return "";
        if (title.length() <= WrittenBookContent.TITLE_MAX_LENGTH) return title;
        return title.substring(0, WrittenBookContent.TITLE_MAX_LENGTH);
    }

    /**
     * Creates an {@link ItemStack} for the given lore book definition using 1.21.1 DataComponents.
     */
    public static ItemStack createStack(LoreBookDefinition def, HolderLookup.Provider registries) {
        return createStack(def, registries, def.generation());
    }

    /**
     * Creates an {@link ItemStack} with an explicit generation (clamped to {@code 0..3}),
     * used when extracting banked spare copies from the Codex.
     */
    public static ItemStack createStack(LoreBookDefinition def, HolderLookup.Provider registries, int generation) {
        ItemStack stack = new ItemStack(ModItems.LORE_BOOK.get());
        int clampedGen = Math.max(0, Math.min(WrittenBookContent.MAX_GENERATION, generation));

        List<Filterable<Component>> pages = new ArrayList<>(def.pages().size());
        for (String raw : def.pages()) {
            Component comp = null;
            try {
                comp = Component.Serializer.fromJson(raw, registries);
            } catch (Exception ignored) {
                // Fall back to plain literal text, matching vanilla / Forge 2.2.2
            }
            if (comp == null) {
                comp = Component.literal(raw);
            }
            pages.add(Filterable.passThrough(comp));
        }

        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough(truncateForWrittenBook(def.title())),
                def.author(),
                clampedGen,
                List.copyOf(pages),
                true
        );
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, content);

        LoreMeta meta = new LoreMeta(
                def.id(),
                Optional.ofNullable(def.titleColor()),
                Optional.ofNullable(def.authorColor()),
                Optional.ofNullable(def.description()).filter(s -> !s.isEmpty()),
                Optional.ofNullable(def.descriptionColor()),
                def.hideGeneration(),
                Optional.of(def.title()),
                def.showGlint(),
                Optional.ofNullable(def.category()).filter(s -> !s.isEmpty()),
                def.codexExclude()
        );
        stack.set(ModDataComponents.LORE_META.get(), meta);

        return stack;
    }
}
