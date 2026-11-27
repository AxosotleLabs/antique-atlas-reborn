package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.client.minimap.MinimapRenderer;
import net.axolabs.antique_atlas_reborn.event.ClientConnectionHandler;
import net.axolabs.antique_atlas_reborn.event.KeybindsHandler;
import net.axolabs.antique_atlas_reborn.register.MenuRegistries;
import net.axolabs.antique_atlas_reborn.register.client.ClientRegistries;
import net.axolabs.antique_atlas_reborn.ui.screen.MapTableScreen;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.server.packs.PackType;

//? if >=1.21.9 {
/*import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
*///?} else {
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
//?}
//? if diorama && <1.21.6 {
import net.axolabs.antique_atlas_reborn.client.diorama.AtlasShaders;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;

import java.io.IOException;
import java.io.UncheckedIOException;
//?}

/** Клиентские события и регистрация Fabric → общие обработчики (аналог NeoForgeClientEvents и NeoForgeClientModEvents). */
public final class FabricClientEvents {

    private FabricClientEvents() {
    }

    public static void register() {
        KeybindsHandler.KEYS.forEach(KeyBindingHelper::registerKeyBinding);
        MenuScreens.register(MenuRegistries.MAP_TABLE_MENU.get(), MapTableScreen::new);

        // мипы маркеров соберёт первая загрузка ресурсов (marker_mips), до неё ресурсы не готовы
        //? if >=1.21.9 {
        /*var resources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        ClientRegistries.reloadListeners().forEach(resources::registerReloader);
        // без порядка ResourceLoader сортирует слушателей сам, и провайдеры тайлов читают ещё пустые текстуры
        ClientRegistries.reloadOrder(resources::addReloaderOrdering);
        *///?} else {
        var resources = ResourceManagerHelper.get(PackType.CLIENT_RESOURCES);
        ClientRegistries.reloadListeners().forEach((id, listener) -> resources.registerReloadListener(new FabricReloadListener(id, listener)));
        //?}

        // (с 1.21.6 пайплайны акварели Diorama компилируются при первом использовании)
        //? if diorama && <1.21.6 {
        CoreShaderRegistrationCallback.EVENT.register(context -> AtlasShaders.register((id, format, onLoad) -> {
            try {
                context.register(id, format, onLoad);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }));
        //?}

        //? if >=1.21.9 {
        /*// под чатом, как слой GUI на NeoForge
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, MinimapRenderer.LAYER, MinimapRenderer.INSTANCE::render);
        *///?} else {
        // HudRenderCallback рисует поверх всего HUD; F1 MinimapRenderer проверяет сам
        HudRenderCallback.EVENT.register(MinimapRenderer.INSTANCE::render);
        //?}

        ClientTickEvents.START_CLIENT_TICK.register(client -> DioramaUtil.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> KeybindsHandler.onClientTick());

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.player != null) ClientConnectionHandler.onLoggingIn(client.player);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientConnectionHandler.onLoggingOut());
    }
}
