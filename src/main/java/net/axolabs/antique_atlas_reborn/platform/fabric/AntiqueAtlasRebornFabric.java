package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
//? if accessories {
import net.axolabs.antique_atlas_reborn.compat.AccessoriesCompat;
//?}
//? if trinkets {
/*import net.axolabs.antique_atlas_reborn.compat.TrinketsCompat;
*///?}
import net.axolabs.antique_atlas_reborn.network.PacketRegistries;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.fabricmc.api.ModInitializer;

public class AntiqueAtlasRebornFabric implements ModInitializer {

    @Override
    public void onInitialize() {

        Platform.init(FabricPlatformHelper.INSTANCE);

        AntiqueAtlasReborn.init();
        PacketRegistries.register(new FabricPacketRegistrar());
        FabricEvents.register();

        // компаты слота трогаем только при установленном моде, иначе его классов нет в рантайме
        //? if accessories {
        if (Platform.isModLoaded(AccessoryUtil.ACCESSORIES)) AccessoriesCompat.registerAtlas();
        //?}
        //? if trinkets {
        /*if (Platform.isModLoaded(AccessoryUtil.TRINKETS)) TrinketsCompat.registerAtlas();
        *///?}

    }
}
