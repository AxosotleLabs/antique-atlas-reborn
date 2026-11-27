package net.axolabs.antique_atlas_reborn.api.impl;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.TileAPI;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.network.c2s.PutTileC2SPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DeleteGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutTileS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class TileApiImpl implements TileAPI {

    @Override
    public void putTile(Level level, int atlasID, ResourceLocation tile, int chunkX, int chunkZ) {
        if (tile == null) {
            AntiqueAtlasReborn.LOGGER.error("Attempted to put custom tile with null name");
            return;
        }
        if (level.isClientSide()) {
            new PutTileC2SPacket(atlasID, chunkX, chunkZ, tile).send();
            return;
        }

        var dimension = level.dimension();
        var data = AtlasStorage.TILES.getData(atlasID, level);
        data.setTile(dimension, chunkX, chunkZ, tile);

        var packet = new PutTileS2CPacket(atlasID, dimension, chunkX, chunkZ, tile);
        for (var player : data.getSyncedPlayers()) {
            if (player instanceof ServerPlayer sp) packet.send(sp);
        }
    }

    @Override
    public ResourceLocation getTile(Level level, int atlasID, int chunkX, int chunkZ) {
        return AtlasStorage.TILES.getData(atlasID, level).getWorldData(level.dimension()).getTile(chunkX, chunkZ);
    }

    // глобальные тайлы клиент хранит для всех измерений (при логине шлются все) — рассылаем всем
    @Override
    public void putGlobalTile(Level level, ResourceLocation tile, int chunkX, int chunkZ) {
        if (tile == null) {
            AntiqueAtlasReborn.LOGGER.error("Attempted to put global tile with null name");
            return;
        }
        if (level.isClientSide()) {
            AntiqueAtlasReborn.LOGGER.warn("Client attempted to put global tile");
            return;
        }

        AtlasStorage.GLOBAL_TILES.getData(level).setTile(chunkX, chunkZ, tile);
        new PutGlobalTileS2CPacket(level.dimension(), chunkX, chunkZ, tile).sendToAll();
    }

    @Override
    public ResourceLocation getGlobalTile(Level level, int chunkX, int chunkZ) {
        return AtlasStorage.GLOBAL_TILES.getData(level).getTile(chunkX, chunkZ);
    }

    @Override
    public void deleteGlobalTile(Level level, int chunkX, int chunkZ) {
        if (level.isClientSide()) {
            AntiqueAtlasReborn.LOGGER.warn("Client attempted to delete global tile");
            return;
        }

        var data = AtlasStorage.GLOBAL_TILES.getData(level);
        if (data.getTile(chunkX, chunkZ) == null) return;
        data.removeTile(chunkX, chunkZ);
        new DeleteGlobalTileS2CPacket(level.dimension(), chunkX, chunkZ).sendToAll();
    }
}
