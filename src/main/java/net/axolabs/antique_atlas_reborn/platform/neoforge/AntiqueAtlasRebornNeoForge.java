package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AntiqueAtlasReborn.MODID)
public class AntiqueAtlasRebornNeoForge {

    public AntiqueAtlasRebornNeoForge(IEventBus modEventBus, ModContainer modContainer) {

        var platform = new NeoForgePlatformHelper();
        Platform.init(platform);

        AntiqueAtlasReborn.init();
        platform.registerAll(modEventBus);

    }
}
