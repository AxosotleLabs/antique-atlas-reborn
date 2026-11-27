package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
//? if curios {
import net.axolabs.antique_atlas_reborn.compat.CuriosCompat;
//?}
import net.axolabs.antique_atlas_reborn.network.PacketRegistries;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

//? if >=1.21.4 {
/*@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID)
*///?} else {
@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, bus = EventBusSubscriber.Bus.MOD)
//?}
public final class NeoForgeModEvents {

    private NeoForgeModEvents() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(AntiqueAtlasReborn.MODID).versioned(PacketRegistries.VERSION);
        PacketRegistries.register(new NeoForgePacketRegistrar(registrar));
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
