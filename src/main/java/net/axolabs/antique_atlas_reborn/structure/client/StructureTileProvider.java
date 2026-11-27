package net.axolabs.antique_atlas_reborn.structure.client;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.axolabs.antique_atlas_reborn.texture.TerrainTileProvider;
import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;
import java.util.Map;

/** Чем меньше priority, тем важнее тайл: он не перетирается тайлами с большим priority. */
public record StructureTileProvider(ResourceLocation id, int priority, Map<ChunkMatcher, TileTexture[]> matchers) {
    public static final int DEFAULT_PRIORITY = 999;


    public void apply(BoundingBox box, List<StructureSummary.Junction> junctions,
                      Long2ObjectMap<TileTexture> tiles, Long2IntMap priorities) {
        matchers.forEach((matcher, textures) -> {
            for (var it = matcher.matches(box, junctions).iterator(); it.hasNext(); ) {
                long pos = it.nextLong();
                if (priorities.containsKey(pos) && priorities.get(pos) < priority) continue;
                tiles.put(pos, TerrainTileProvider.pick(textures, ChunkPos.getX(pos), ChunkPos.getZ(pos)));
                priorities.put(pos, priority);
            }
        });
    }
}
