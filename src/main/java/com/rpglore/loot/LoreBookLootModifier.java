package com.rpglore.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rpglore.RpgLoreMod;
import com.rpglore.config.LoreBookRegistry;
import com.rpglore.config.LoreBookRegistry.MatchedDrop;
import com.rpglore.config.ServerConfig;
import com.rpglore.lore.DropConditionContext;
import com.rpglore.lore.LoreBookDefinition;
import com.rpglore.lore.LoreBookItem;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class LoreBookLootModifier extends LootModifier {

    public static final Supplier<MapCodec<LoreBookLootModifier>> CODEC = () ->
            RecordCodecBuilder.mapCodec(inst -> codecStart(inst)
                    .apply(inst, LoreBookLootModifier::new));

    public LoreBookLootModifier(LootItemCondition[] conditionsIn) {
        super(conditionsIn);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!ServerConfig.ENABLE_ENTITY_DROPS.get()) return generatedLoot;

        Entity victimEntity = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (!(victimEntity instanceof LivingEntity victim)) return generatedLoot;

        // Determine killer: check ATTACKING_ENTITY first, then LAST_DAMAGE_PLAYER as fallback.
        Player player = null;
        Entity killerEntity = context.getParamOrNull(LootContextParams.ATTACKING_ENTITY);
        if (killerEntity instanceof Player p) {
            player = p;
        } else {
            player = context.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
        }

        // Check if player kill is required globally
        if (!ServerConfig.ALLOW_NON_PLAYER_KILLS.get() && player == null) return generatedLoot;

        // Check hostile mob filter
        if (ServerConfig.ONLY_HOSTILE_MOBS.get()) {
            if (victim.getType().getCategory() != MobCategory.MONSTER) return generatedLoot;
        }

        DropConditionContext ctx = DropConditionContext.from(context, victim, player);

        List<MatchedDrop> matching = LoreBookRegistry.getMatchingBooks(ctx);
        if (matching.isEmpty()) return generatedLoot;

        // Calculate effective global drop chance
        double globalChance = ServerConfig.GLOBAL_DROP_CHANCE.get();
        if (ServerConfig.LOOT_SCALING.get() && player != null) {
            ItemStack toolUsed = context.getParamOrNull(LootContextParams.TOOL);
            if (toolUsed == null) toolUsed = player.getMainHandItem();
            int lootingLevel = getLootingLevel(toolUsed, context.getLevel().registryAccess());
            globalChance += lootingLevel * 0.01;
        }

        RandomSource random = context.getRandom();
        int maxBooks = ServerConfig.MAX_BOOKS_PER_KILL.get();
        boolean useWeights = ServerConfig.ENABLE_PER_BOOK_WEIGHTS.get();

        // Split candidates into those with and without base_chance overrides.
        List<MatchedDrop> withOverride = new ArrayList<>();
        List<MatchedDrop> withoutOverride = new ArrayList<>();
        for (MatchedDrop match : matching) {
            if (match.rule().condition().baseChance() != null) {
                withOverride.add(match);
            } else {
                withoutOverride.add(match);
            }
        }

        int droppedCount = 0;
        HolderLookup.Provider registries = context.getLevel().registryAccess();

        for (MatchedDrop match : withOverride) {
            if (droppedCount >= maxBooks) break;
            if (random.nextDouble() < match.rule().condition().baseChance()) {
                if (addBookToLoot(match, player, generatedLoot, victim, registries)) {
                    droppedCount++;
                }
            }
        }

        if (droppedCount < maxBooks && !withoutOverride.isEmpty() && random.nextDouble() < globalChance) {
            int remaining = maxBooks - droppedCount;
            List<MatchedDrop> selected = selectBooks(withoutOverride, random, remaining, useWeights);
            for (MatchedDrop match : selected) {
                addBookToLoot(match, player, generatedLoot, victim, registries);
            }
        }

        return generatedLoot;
    }

    private static int getLootingLevel(ItemStack toolUsed, HolderLookup.Provider registries) {
        if (toolUsed.isEmpty()) return 0;
        Optional<HolderLookup.RegistryLookup<Enchantment>> enchLookup =
                registries.lookup(Registries.ENCHANTMENT);
        if (enchLookup.isEmpty()) return 0;
        Optional<Holder.Reference<Enchantment>> looting = enchLookup.get().get(Enchantments.LOOTING);
        return looting.map(toolUsed::getEnchantmentLevel).orElse(0);
    }

    private boolean addBookToLoot(MatchedDrop match, @Nullable Player player,
                                  ObjectArrayList<ItemStack> generatedLoot, LivingEntity victim,
                                  HolderLookup.Provider registries) {
        LoreBookDefinition def = match.definition();
        int maxCopies = match.rule().condition().maxCopiesPerPlayer();

        if (player != null && maxCopies >= 0) {
            if (!LoreBookRegistry.canPlayerReceive(player.getUUID(), def.id(), maxCopies)) {
                return false;
            }
        }

        RpgLoreMod.LOGGER.debug("Dropping lore book '{}' from {}", def.id(),
                victim.getType().getDescriptionId());

        generatedLoot.add(LoreBookItem.createStack(def, registries));

        if (player != null && maxCopies >= 0) {
            LoreBookRegistry.recordPlayerReceived(player.getUUID(), def.id());
        }
        return true;
    }

    private static List<MatchedDrop> selectBooks(
            List<MatchedDrop> candidates, RandomSource random, int max, boolean useWeights) {

        if (candidates.size() <= max) {
            return candidates;
        }

        List<MatchedDrop> selected = new ArrayList<>();
        List<MatchedDrop> pool = new ArrayList<>(candidates);

        for (int i = 0; i < max && !pool.isEmpty(); i++) {
            if (useWeights) {
                double totalWeight = pool.stream().mapToDouble(m -> m.definition().weight()).sum();
                double roll = random.nextDouble() * totalWeight;
                double cumulative = 0;

                MatchedDrop pick = pool.get(pool.size() - 1);
                for (MatchedDrop match : pool) {
                    cumulative += match.definition().weight();
                    if (roll < cumulative) {
                        pick = match;
                        break;
                    }
                }
                selected.add(pick);
                pool.remove(pick);
            } else {
                int idx = random.nextInt(pool.size());
                selected.add(pool.remove(idx));
            }
        }

        return selected;
    }
}
