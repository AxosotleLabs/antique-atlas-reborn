package net.axolabs.antique_atlas_reborn.structure.client;

import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/**
 * Метка структуры в центре чанка старта. name == null — без подсказки при наведении.
 * structure + чанк старта — ключ для проверки, открыта ли структура в атласе ({@link #isDiscovered}).
 */
public record StructureMarker(ResourceLocation structure, int chunkX, int chunkZ, @Nullable Component name, StructureMarkerTexture texture) {

    public long startChunk() {
        return ChunkPos.asLong(chunkX, chunkZ);
    }

    /** Структура открыта в атласе и чанк старта разведан. */
    public boolean isDiscovered(WorldData worldData) {
        return worldData.hasTileAt(chunkX, chunkZ) && worldData.isStructureDiscovered(structure, startChunk());
    }

    public int x() {
        return SectionPos.sectionToBlockCoord(chunkX, 8);
    }

    public int z() {
        return SectionPos.sectionToBlockCoord(chunkZ, 8);
    }
}
