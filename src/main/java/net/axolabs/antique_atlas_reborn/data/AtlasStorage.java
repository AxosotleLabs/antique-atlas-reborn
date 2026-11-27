package net.axolabs.antique_atlas_reborn.data;

import net.axolabs.antique_atlas_reborn.data.scanning.WorldScanner;
import net.axolabs.antique_atlas_reborn.marker.GlobalMarkersDataHandler;
import net.axolabs.antique_atlas_reborn.marker.MarkersDataHandler;
import net.axolabs.antique_atlas_reborn.structure.StructureDataHandler;

public final class AtlasStorage {

    public static final WorldScanner SCANNER = new WorldScanner();
    public static final TileDataHandler TILES = new TileDataHandler();
    public static final MarkersDataHandler MARKERS = new MarkersDataHandler();
    public static final GlobalTileDataHandler GLOBAL_TILES = new GlobalTileDataHandler();
    public static final GlobalMarkersDataHandler GLOBAL_MARKERS = new GlobalMarkersDataHandler();
    public static final StructureDataHandler STRUCTURES = new StructureDataHandler();


    private AtlasStorage() {
    }
}
