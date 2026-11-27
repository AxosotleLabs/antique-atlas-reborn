package net.axolabs.antique_atlas_reborn.data.scanning;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Сумеречный лес (Twilight Forest). Кроны там сплошные и высокие, поэтому высота берётся без листвы —
 * иначе густой лес рисуется холмами. Зависимости от мода нет, только ключ измерения.
 */
public class TileDetectorTwilight extends TileDetectorBase {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("twilightforest", "twilight_forest"));

    // sea_level из twilightforest:twilight_noise_gen (мир сдвинут вниз: min_y = -32, вода на 0)
    private static final int SEA_LEVEL = 0;


    public TileDetectorTwilight() {
        super(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
    }

    @Override
    protected int getSeaLevel(Level level) {
        return SEA_LEVEL;
    }
}
