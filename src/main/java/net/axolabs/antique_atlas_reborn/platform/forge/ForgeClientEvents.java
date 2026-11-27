package net.axolabs.antique_atlas_reborn.platform.forge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.event.ClientConnectionHandler;
import net.axolabs.antique_atlas_reborn.event.KeybindsHandler;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Клиентские события Forge (игровая шина) → общие обработчики. */
@Mod.EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, value = Dist.CLIENT)
public final class ForgeClientEvents {

    private ForgeClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) DioramaUtil.onClientTick();
        else KeybindsHandler.onClientTick();
    }

    /** Миникарта Diorama — оверлей GUI (метки Diorama рисуются не оверлеем, их глушит миксин). */
    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Pre event) {
        if (DioramaUtil.isHiddenLayer(event.getOverlay().id())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientConnectionHandler.onLoggingIn(event.getPlayer());
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientConnectionHandler.onLoggingOut();
    }
}
