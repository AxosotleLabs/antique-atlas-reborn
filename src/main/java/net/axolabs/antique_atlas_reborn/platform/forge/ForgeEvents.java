package net.axolabs.antique_atlas_reborn.platform.forge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.event.CaveLayerHandler;
import net.axolabs.antique_atlas_reborn.event.PlayerConnectionHandler;
import net.axolabs.antique_atlas_reborn.event.WorldScanHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** События Forge → общие обработчики из event/ (как NeoForgeEvents). */
@Mod.EventBusSubscriber(modid = AntiqueAtlasReborn.MODID)
public final class ForgeEvents {

    private ForgeEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) WorldScanHandler.onServerTick();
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

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(CaveLayerHandler.createReloadListener());
    }

    /** И вход игрока (getPlayer() != null), и /reload для всех. */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        var player = event.getPlayer();
        CaveLayerHandler.onDatapackSync(player != null ? List.of(player) : event.getPlayerList().getPlayers());
    }
}
