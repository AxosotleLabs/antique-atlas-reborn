package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.minimap.MinimapRenderer;
import net.axolabs.antique_atlas_reborn.event.KeybindsHandler;
import net.axolabs.antique_atlas_reborn.register.MenuRegistries;
import net.axolabs.antique_atlas_reborn.register.client.ClientRegistries;
import net.axolabs.antique_atlas_reborn.ui.screen.MapTableScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

//? if >=1.21.4 {
/*import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
*///?} else {
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
//?}
//? if diorama {
import net.axolabs.antique_atlas_reborn.client.diorama.AtlasShaders;
//?}
//? if diorama && >=1.21.6 {
/*import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
*///?} elif diorama {
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
//?}

/** Клиентская регистрация NeoForge (шина мода) → ClientRegistries. */
//? if >=1.21.4 {
/*@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, value = Dist.CLIENT)
*///?} else {
@EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
//?}
public final class NeoForgeClientModEvents {

    private NeoForgeClientModEvents() {
    }

    //? if >=1.21.4 {
    /*@SubscribeEvent
    public static void onRegisterReloadListeners(AddClientReloadListenersEvent event) {
        ClientRegistries.reloadListeners().forEach(event::addListener);
        ClientRegistries.reloadOrder(event::addDependency);
    }
    *///?} else {
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        ClientRegistries.reloadListeners().values().forEach(event::registerReloadListener);
    }
    //?}

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(MenuRegistries.MAP_TABLE_MENU.get(), MapTableScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        // под чатом и списком игроков, но над прицелом и хотбаром
        event.registerBelow(VanillaGuiLayers.CHAT, MinimapRenderer.LAYER, MinimapRenderer.INSTANCE::render);
    }

    //? if diorama && >=1.21.6 {
    /*// пайплайны акварели Diorama компилируются вместе с ванильными
    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        AtlasShaders.pipelines().forEach(event::registerPipeline);
    }
    *///?} elif diorama {
    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        AtlasShaders.register((id, format, onLoad) -> {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), id, format), onLoad);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }
    //?}

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        //? if >=1.21.9 {
        /*event.registerCategory(KeybindsHandler.CATEGORY);
        *///?}
        KeybindsHandler.KEYS.forEach(event::register);
    }
}
