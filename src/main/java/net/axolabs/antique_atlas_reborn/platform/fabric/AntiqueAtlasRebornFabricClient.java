package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.network.PacketRegistries;
import net.fabricmc.api.ClientModInitializer;

public class AntiqueAtlasRebornFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        PacketRegistries.register(new FabricClientPacketRegistrar());
        FabricClientEvents.register();

    }
}
