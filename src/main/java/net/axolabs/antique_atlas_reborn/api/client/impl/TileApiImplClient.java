package net.axolabs.antique_atlas_reborn.api.client.impl;

import net.axolabs.antique_atlas_reborn.api.client.ClientTileAPI;
import net.axolabs.antique_atlas_reborn.client.TileRenderIterator;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.network.c2s.PutTileC2SPacket;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public class TileApiImplClient implements ClientTileAPI {

    @Override
    public void putTile(Level world, int atlasID, ResourceLocation tile, int chunkX, int chunkZ) {
        new PutTileC2SPacket(atlasID, chunkX, chunkZ, tile).send();
    }

    @Override
    public ResourceLocation getTile(Level world, int atlasID, int chunkX, int chunkZ) {
        return AtlasStorage.TILES.getData(atlasID, world).getWorldData(world.dimension()).getTile(chunkX, chunkZ);
    }

    @Override
    public void putGlobalTile(Level world, ResourceLocation tile, int chunkX, int chunkZ) {
    }

    @Override
    public ResourceLocation getGlobalTile(Level world, int chunkX, int chunkZ) {
        return AtlasStorage.GLOBAL_TILES.getData(world).getTile(chunkX, chunkZ);
    }

    @Override
    public void deleteGlobalTile(Level world, int chunkX, int chunkZ) {
    }

    @Override
    public TileRenderIterator getTiles(Level world, int atlasID, Rect scope, int step) {
        var iter = new TileRenderIterator(AtlasStorage.TILES.getData(atlasID, world).getWorldData(world.dimension()));
        iter.setScope(scope);
        iter.setStep(step);
        return iter;
    }
}
