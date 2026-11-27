package net.axolabs.antique_atlas_reborn.data.scanning;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.util.FeatureTiles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jetbrains.annotations.Nullable;

public class TileDetectorNether extends TileDetectorBase {
    private static final int AIR_PROBE_LEVEL = 50;
    private static final int LAVA_SEA_LEVEL = 31;
    private static final int PRIORITY_LAVA = 1;
    private static final int MAX_RADIUS = 6;

    @Override
    public @Nullable ResourceLocation getBiomeID(Level level, ChunkAccess chunk) {
        var freq = new Object2IntOpenHashMap<ResourceLocation>(8);

        for (int z = SAMPLE_START; z < 16; z += SAMPLE_STEP) {
            for (int x = SAMPLE_START; x < 16; x += SAMPLE_STEP) {
                var biome = biome(chunk, x, LAVA_SEA_LEVEL, z);
                if (!biome.nether()) {
                    freq.addTo(biome.id(), biome.priority());
                    continue;
                }
                if (blockAt(chunk, x, LAVA_SEA_LEVEL, z).is(Blocks.LAVA)) {
                    freq.addTo(FeatureTiles.LAVA, PRIORITY_LAVA);
                    continue;
                }
                if (blockAt(chunk, x, AIR_PROBE_LEVEL, z).isAir()) {
                    freq.addTo(FeatureTiles.LAVA_SHORE, 1);
                    continue;
                }
                freq.addTo(biome.id(), 2);
            }
        }
        return mostFrequent(freq);
    }

    @Override
    public int getScanRadius() {
        return Math.min(super.getScanRadius(), MAX_RADIUS);
    }
}
