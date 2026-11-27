package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.event.CaveLayerHandler;
import net.axolabs.antique_atlas_reborn.event.PlayerConnectionHandler;
import net.axolabs.antique_atlas_reborn.event.WorldScanHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
//? if >=1.21.4 {
/*import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
*///?} else {
import net.neoforged.neoforge.event.AddReloadListenerEvent;
//?}
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/** События NeoForge → общие обработчики из event/. */
@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID)
public final class NeoForgeEvents {

    private NeoForgeEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        WorldScanHandler.onServerTick();
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        WorldScanHandler.onLevelLoad(level);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        WorldScanHandler.onLevelUnload(level);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WorldScanHandler.onServerStopped();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerConnectionHandler.onPlayerLogin(player);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerConnectionHandler.onPlayerLogout(player);
    }

    //? if >=1.21.4 {
    /*@SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(CaveLayerHandler.RELOAD_LISTENER_ID, CaveLayerHandler.createReloadListener());
    }
    *///?} else {
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(CaveLayerHandler.createReloadListener());
    }
    //?}

    /** И вход игрока (getPlayer() != null), и /reload для всех. */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        var player = event.getPlayer();
        CaveLayerHandler.onDatapackSync(player != null ? List.of(player) : event.getPlayerList().getPlayers());
    }
}
