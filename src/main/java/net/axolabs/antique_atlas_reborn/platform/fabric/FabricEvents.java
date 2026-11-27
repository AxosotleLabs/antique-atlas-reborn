package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.event.CaveLayerHandler;
import net.axolabs.antique_atlas_reborn.event.PlayerConnectionHandler;
import net.axolabs.antique_atlas_reborn.event.WorldScanHandler;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
//? if >=1.21.9 {
/*import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
*///?} else {
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
//?}
import net.minecraft.server.packs.PackType;

import java.util.List;

/** События Fabric → общие обработчики из event/ (аналог NeoForgeEvents и NeoForgeModEvents). */
public final class FabricEvents {

    private FabricEvents() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(FabricPlatformHelper.INSTANCE::setServer);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            WorldScanHandler.onServerStopped();
            FabricPlatformHelper.INSTANCE.setServer(null);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> WorldScanHandler.onServerTick());
        ServerWorldEvents.LOAD.register((server, level) -> WorldScanHandler.onLevelLoad(level));
        ServerWorldEvents.UNLOAD.register((server, level) -> WorldScanHandler.onLevelUnload(level));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PlayerConnectionHandler.onPlayerLogin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PlayerConnectionHandler.onPlayerLogout(handler.player));

        //? if >=1.21.9 {
        /*ResourceLoader.get(PackType.SERVER_DATA).registerReloader(CaveLayerHandler.RELOAD_LISTENER_ID, CaveLayerHandler.createReloadListener());
        *///?} else {
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
                new FabricReloadListener(CaveLayerHandler.RELOAD_LISTENER_ID, CaveLayerHandler.createReloadListener()));
        //?}
        // и вход игрока, и /reload — для каждого игрока
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> CaveLayerHandler.onDatapackSync(List.of(player)));

        ItemGroupEvents.modifyEntriesEvent(ItemRegistries.CREATIVE_TAB).register(entries -> ItemRegistries.addCreativeTabItems(entries::accept));
    }
}
