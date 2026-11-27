package net.axolabs.antique_atlas_reborn;

import com.mojang.logging.LogUtils;
import net.axolabs.antique_atlas_reborn.data.AtlasIdData;
import net.axolabs.antique_atlas_reborn.register.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

/** Общая часть мода. Точки входа лоадеров — platform/neoforge и platform/fabric. */
public class AntiqueAtlasReborn {
    public static final String MODID = "antique_atlas_reborn";

    public static final Logger LOGGER = LogUtils.getLogger();


    /** Регистрирует всё общее; вызывается точкой входа лоадера после Platform.init. */
    public static void init() {

        DataComponentRegistries.register();
        BlockRegistries.register();
        ItemRegistries.register();
        BlockEntityRegistries.register();
        MenuRegistries.register();
        MarkerRegistries.register();

    }

    public static ResourceLocation prefix(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** @deprecated используй {@link AtlasIdData#get(Level)} */
    @Deprecated
    public static AtlasIdData getAtlasIdData(Level level) {
        return AtlasIdData.get(level);
    }
}
