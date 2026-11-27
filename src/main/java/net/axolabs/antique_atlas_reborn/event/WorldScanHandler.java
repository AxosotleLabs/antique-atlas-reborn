package net.axolabs.antique_atlas_reborn.event;

import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.minecraft.server.level.ServerLevel;

public final class WorldScanHandler {

    private WorldScanHandler() {
    }

    public static void onServerTick() {
        AtlasStorage.SCANNER.applyResults();
    }

    public static void onLevelLoad(ServerLevel level) {
        AtlasStorage.GLOBAL_MARKERS.onWorldLoad(level);
        AtlasStorage.GLOBAL_TILES.onWorldLoad(level);
    }

    public static void onLevelUnload(ServerLevel level) {
        AtlasStorage.SCANNER.onLevelUnload(level.dimension());
        AtlasStorage.STRUCTURES.onLevelUnload(level.dimension());
        AtlasStorage.GLOBAL_TILES.onWorldUnload(level);
    }

    public static void onServerStopped() {
        AtlasStorage.SCANNER.onServerStopped();
        AtlasStorage.STRUCTURES.onServerStopped();
        AtlasStorage.TILES.onServerStopped();
        AtlasStorage.GLOBAL_TILES.onServerStopped();
    }
}
