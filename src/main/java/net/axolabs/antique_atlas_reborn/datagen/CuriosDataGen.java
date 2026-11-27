package net.axolabs.antique_atlas_reborn.datagen;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Датаген Curios. Вызывается из {@link DataGenerators} только при установленном Curios. */
public final class CuriosDataGen {

    private CuriosDataGen() {
    }

    public static void register(GatherDataEvent event) {
        var generator = event.getGenerator();
        generator.addProvider(event.includeServer(), new CuriosProvider(AntiqueAtlasReborn.MODID,
                generator.getPackOutput(), event.getExistingFileHelper(), event.getLookupProvider()));
    }
}
