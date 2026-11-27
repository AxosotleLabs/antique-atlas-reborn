package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.ui.screen.AtlasConfigScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = AntiqueAtlasReborn.MODID, dist = Dist.CLIENT)
public class AntiqueAtlasRebornNeoForgeClient {

    public AntiqueAtlasRebornNeoForgeClient(ModContainer modContainer) {

        modContainer.registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> new AtlasConfigScreen(parent));

    }
}
