package net.axolabs.antique_atlas_reborn.platform.forge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

//? if curios {
import net.axolabs.antique_atlas_reborn.compat.CuriosCompat;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
//?}

@Mod.EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeModEvents {

    private ForgeModEvents() {
    }

    @SubscribeEvent
    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != ItemRegistries.CREATIVE_TAB) return;
        ItemRegistries.addCreativeTabItems(event::accept);
    }

    //? if curios {
    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        // CuriosCompat трогаем только при установленном Curios, иначе его классов нет в рантайме
        if (ModList.get().isLoaded(AccessoryUtil.CURIOS)) event.enqueueWork(CuriosCompat::registerAtlas);
    }
    //?}
}
