package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.event.ClientConnectionHandler;
import net.axolabs.antique_atlas_reborn.event.KeybindsHandler;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

/** Клиентские события NeoForge (игровая шина) → общие обработчики. */
@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, value = Dist.CLIENT)
public final class NeoForgeClientEvents {

    private NeoForgeClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        DioramaUtil.onClientTick();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        KeybindsHandler.onClientTick();
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientConnectionHandler.onLoggingIn(event.getPlayer());
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientConnectionHandler.onLoggingOut();
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (DioramaUtil.isHiddenLayer(event.getName())) event.setCanceled(true);
    }
}
