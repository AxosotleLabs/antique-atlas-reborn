package net.axolabs.antique_atlas_reborn.event;

import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerConnectionHandler {

    private PlayerConnectionHandler() {
    }

    public static void onPlayerLogin(ServerPlayer player) {
        AtlasStorage.GLOBAL_MARKERS.onPlayerLogin(player);
        AtlasStorage.GLOBAL_TILES.onPlayerLogin(player);
        AtlasStorage.STRUCTURES.onPlayerLogin(player);
    }

    public static void onPlayerLogout(ServerPlayer player) {
        AtlasStorage.SCANNER.onPlayerLogout(player.getUUID());
    }
}
