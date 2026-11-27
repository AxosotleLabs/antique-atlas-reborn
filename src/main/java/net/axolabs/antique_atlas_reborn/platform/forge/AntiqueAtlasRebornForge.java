package net.axolabs.antique_atlas_reborn.platform.forge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketRegistries;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Точка входа Forge (1.20.1): как у NeoForge, но шина мода — из FMLJavaModLoadingContext. */
@Mod(AntiqueAtlasReborn.MODID)
public class AntiqueAtlasRebornForge {

    public AntiqueAtlasRebornForge() {

        var modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        var platform = new ForgePlatformHelper();
        Platform.init(platform);

        if (FMLEnvironment.dist == Dist.CLIENT) ForgeClientModEvents.registerConfigScreen();

        AntiqueAtlasReborn.init();
        platform.registerAll(modEventBus);
        // каналы регистрируются сразу: типы пакетов и серверные обработчики; клиентские — в ForgeClientModEvents
        PacketRegistries.register(new ForgePacketRegistrar(false));

    }
}
