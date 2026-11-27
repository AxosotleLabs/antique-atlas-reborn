package net.axolabs.antique_atlas_reborn.api.client;

import net.axolabs.antique_atlas_reborn.api.TileAPI;
import net.axolabs.antique_atlas_reborn.client.TileRenderIterator;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.world.level.Level;

public interface ClientTileAPI extends TileAPI {
    TileRenderIterator getTiles(Level world, int atlasID, Rect scope, int step);
}
