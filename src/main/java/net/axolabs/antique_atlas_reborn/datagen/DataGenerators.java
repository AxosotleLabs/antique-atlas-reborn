package net.axolabs.antique_atlas_reborn.datagen;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class DataGenerators {

    private DataGenerators() {
    }

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var efh = event.getExistingFileHelper();
        var lookup = event.getLookupProvider();
        var server = event.includeServer();

        generator.addProvider(server, new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(BlockLootTableProvider::new, LootContextParamSets.BLOCK)), lookup));

        var blockTags = generator.addProvider(server, new BlockTagProvider(output, lookup, efh));
        generator.addProvider(server, new ItemTagProvider(output, lookup, blockTags.contentsGetter(), efh));
        generator.addProvider(server, new CraftTableProvider(output, lookup));

        // CuriosProvider наследуется от класса Curios — отдельный класс, чтобы без Curios его не грузить
        if (ModList.get().isLoaded(AccessoryUtil.CURIOS)) CuriosDataGen.register(event);
    }
}
