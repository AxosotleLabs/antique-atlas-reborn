package net.axolabs.antique_atlas_reborn.event;

import net.axolabs.antique_atlas_reborn.client.CaveView;
import net.axolabs.antique_atlas_reborn.client.TileReveal;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.structure.client.StructureClientStorage;
import net.axolabs.antique_atlas_reborn.texture.BiomeTileProviders;
import net.axolabs.antique_atlas_reborn.ui.screen.AtlasScreen;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;

public final class ClientConnectionHandler {

    private ClientConnectionHandler() {
    }

    public static void onLoggingIn(LocalPlayer player) {
        resetClientCaches();
        // реестр биомов приходит с сервера; при перезагрузке ресурсов фоллбеки пересчитывает сам BiomeTileProviders
        var biomes = player.level().registryAccess().registryOrThrow(Registries.BIOME);
        BiomeTileProviders.getInstance().registerFallbacks(biomes);
    }

    public static void onLoggingOut() {
        resetClientCaches();
        CaveLayers.clearClient();
        BiomeTileProviders.getInstance().clearFallbacks();
        AtlasScreen.onLoggingOut();
        DioramaUtil.onLoggingOut();
    }

    private static void resetClientCaches() {
        var isRemoteServer = !Minecraft.getInstance().hasSingleplayerServer();
        AtlasStorage.TILES.onClientConnectedToServer(isRemoteServer);
        AtlasStorage.MARKERS.onClientConnectedToServer(isRemoteServer);
        AtlasStorage.GLOBAL_MARKERS.onClientConnectedToServer(isRemoteServer);
        StructureClientStorage.clear();
        TileReveal.clear();
        CaveView.clear();
    }
}
