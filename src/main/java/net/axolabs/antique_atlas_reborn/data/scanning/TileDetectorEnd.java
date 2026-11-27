package net.axolabs.antique_atlas_reborn.data.scanning;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.util.FeatureTiles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

public class TileDetectorEnd extends TileDetectorBase {
    private static final int PRIORITY_END_STONE = 3;

    @Override
    public @Nullable ResourceLocation getBiomeID(Level level, ChunkAccess chunk) {
        int minY = chunk.getMinBuildHeight();
        var freq = new Object2IntOpenHashMap<ResourceLocation>(4);

        for (int z = SAMPLE_START; z < 16; z += SAMPLE_STEP) {
            for (int x = SAMPLE_START; x < 16; x += SAMPLE_STEP) {
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                // пустая колонка: getHeight вернёт minY - 1
                if (top < minY) {
                    freq.addTo(FeatureTiles.END_VOID, 1);
                    continue;
                }
                var biome = biome(chunk, x, top, z);
                if (biome.isVoid()) {
                    freq.addTo(FeatureTiles.END_VOID, 1);
                    continue;
                }
                freq.addTo(biome.id(), blockAt(chunk, x, top, z).is(Blocks.END_STONE) ? PRIORITY_END_STONE : 1);
            }
        }
        return mostFrequent(freq);
    }
}
