package net.axolabs.antique_atlas_reborn.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Тайлы атласов: биомы и кастомные (данжи, деревни...). Координаты — чанки. */
public interface TileAPI {

    /** Ставит тайл в атлас. С клиента — только если игрок держит этот атлас. */
    void putTile(Level world, int atlasID, ResourceLocation tile, int chunkX, int chunkZ);

    /** Локальный тайл атласа (без учёта глобальных). */
    ResourceLocation getTile(Level world, int atlasID, int chunkX, int chunkZ);

    /** Глобальный тайл во всех атласах. Только сервер. */
    void putGlobalTile(Level world, ResourceLocation tile, int chunkX, int chunkZ);

    ResourceLocation getGlobalTile(Level world, int chunkX, int chunkZ);

    /** Удаляет глобальный тайл, поставленный через {@link #putGlobalTile}. Только сервер. */
    void deleteGlobalTile(Level world, int chunkX, int chunkZ);
}
