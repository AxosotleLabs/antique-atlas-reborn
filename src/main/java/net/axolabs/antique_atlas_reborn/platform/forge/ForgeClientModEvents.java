package net.axolabs.antique_atlas_reborn.platform.forge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.minimap.MinimapRenderer;
import net.axolabs.antique_atlas_reborn.event.KeybindsHandler;
import net.axolabs.antique_atlas_reborn.network.PacketRegistries;
import net.axolabs.antique_atlas_reborn.register.MenuRegistries;
import net.axolabs.antique_atlas_reborn.register.client.ClientRegistries;
import net.axolabs.antique_atlas_reborn.ui.screen.AtlasConfigScreen;
import net.axolabs.antique_atlas_reborn.ui.screen.MapTableScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

//? if diorama {
import net.axolabs.antique_atlas_reborn.client.diorama.AtlasShaders;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
//?}

/** Клиентская регистрация Forge (шина мода) → ClientRegistries. */
@Mod.EventBusSubscriber(modid = AntiqueAtlasReborn.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeClientModEvents {

    private ForgeClientModEvents() {
    }

    /** Кнопка «Настройки» в списке модов: свой экран по спеке (ConfigurationScreen есть только в NeoForge). */
    public static void registerConfigScreen() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new AtlasConfigScreen(parent)));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        PacketRegistries.register(new ForgePacketRegistrar(true));
        event.enqueueWork(() -> {
            MenuScreens.register(MenuRegistries.MAP_TABLE_MENU.get(), MapTableScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        ClientRegistries.reloadListeners().values().forEach(event::registerReloadListener);
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        // под чатом, как слой GUI на NeoForge
        event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(), MinimapRenderer.LAYER.getPath(),
                (gui, graphics, partialTick, width, height) -> MinimapRenderer.INSTANCE.render(graphics, partialTick));
    }

    //? if diorama {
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
        KeybindsHandler.KEYS.forEach(event::register);
    }
}
