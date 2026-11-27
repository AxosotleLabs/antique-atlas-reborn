package net.axolabs.antique_atlas_reborn.api.client;

import net.axolabs.antique_atlas_reborn.api.MarkerAPI;
import net.axolabs.antique_atlas_reborn.api.client.impl.MarkerApiImplClient;
import net.axolabs.antique_atlas_reborn.api.client.impl.TileApiImplClient;

public class AtlasClientAPI {
    private static final int VERSION = 5;
    private static final ClientTileAPI TILES = new TileApiImplClient();
    private static final MarkerAPI MARKERS = new MarkerApiImplClient();


    public static int getVersion() {
        return VERSION;
    }

    public static ClientTileAPI getTileAPI() {
        return TILES;
    }

    public static MarkerAPI getMarkerAPI() {
        return MARKERS;
    }
}
