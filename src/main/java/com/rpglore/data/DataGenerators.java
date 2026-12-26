package com.rpglore.data;

import com.rpglore.RpgLoreMod;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Wires data-providers into NeoForge's {@link GatherDataEvent}.
 * Invoked by {@code ./gradlew runData}.
 */
@EventBusSubscriber(modid = RpgLoreMod.MODID)
public final class DataGenerators {

    private DataGenerators() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();

        ModBlockTagsProvider blockTags =
                new ModBlockTagsProvider(output, event.getLookupProvider(), helper);
        generator.addProvider(event.includeServer(), blockTags);

        generator.addProvider(event.includeServer(),
                new ModItemTagsProvider(output, event.getLookupProvider(),
                        blockTags.contentsGetter(), helper));
    }
}
