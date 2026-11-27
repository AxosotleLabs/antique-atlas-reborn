package net.axolabs.antique_atlas_reborn.data.scanning;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.util.BlockUtil;
import net.axolabs.antique_atlas_reborn.util.ConventionalTags;
import net.axolabs.antique_atlas_reborn.util.FeatureTiles;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Слой пещер: горизонтальный срез вокруг высоты игрока. Если пустоты в срезе достаточно — чанк пещерный,
 * тайл = пещерный биом в этой точке, вода/лава — как пруды, иначе общий тайл пещеры.
 * Сплошной камень — без тайла. Вызывается с фонового потока, только чтение загруженного чанка.
 */
public class TileDetectorCaves {
    /** Срез: от y - BELOW до y + ABOVE включительно (y — блок ног игрока). */
    private static final int BELOW = 2;
    private static final int ABOVE = 3;
    /** Минимум открытых клеток из 64 столбцов x 6 слоёв (~6%): одиночный штрек ещё не пещера. */
    private static final int MIN_OPEN = 24;
    /** Над пещерной клеткой должно быть хотя бы столько блоков земли: открытая низина или склон на высоте игрока — не пещера. */
    private static final int MIN_ROOF = 2;
    /** Ниже — зона глубинного сланца: не-пещерный биом рисуется сланцевой пещерой. */
    private static final int DEEPSLATE_Y = 0;

    /** Холдер биома -> тайл слоя пещер (id пещерного биома или общий тайл). Чистится при остановке сервера. */
    private static final Map<Holder<Biome>, ResourceLocation> BIOMES = new ConcurrentHashMap<>();


    public @Nullable ResourceLocation getBiomeID(ChunkAccess chunk, int y) {
        int minY = Math.max(chunk.getMinBuildHeight(), y - BELOW);
        int maxY = Math.min(chunk.getMaxBuildHeight() - 1, y + ABOVE);
        if (minY > maxY) return null;
        int biomeY = QuartPos.fromBlock(Mth.clamp(y, chunk.getMinBuildHeight(), chunk.getMaxBuildHeight() - 1));
        var deep = y < DEEPSLATE_Y;
        var freq = new Object2IntOpenHashMap<ResourceLocation>(4);
        int open = 0;

        for (int z = TileDetectorBase.SAMPLE_START; z < 16; z += TileDetectorBase.SAMPLE_STEP) {
            for (int x = TileDetectorBase.SAMPLE_START; x < 16; x += TileDetectorBase.SAMPLE_STEP) {
                ResourceLocation biome = null;
                // поверхность столбца без листвы: всё, что не ниже неё на MIN_ROOF, — открытое небо, а не пещера
                int roof = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - MIN_ROOF;
                int top = Math.min(maxY, roof);
                for (int by = minY; by <= top; by++) {
                    var state = TileDetectorBase.blockAt(chunk, x, by, z);
                    var fluid = state.getFluidState();
                    if (!fluid.isEmpty()) {
                        freq.addTo(fluid.is(FluidTags.LAVA) ? FeatureTiles.LAVA : FeatureTiles.WATER, 1);
                        open++;
                        continue;
                    }
                    if (!state.isAir() && BlockUtil.blocksMotion(state)) continue;
                    if (biome == null) {
                        biome = biome(chunk, x, biomeY, z);
                        if (deep && biome == FeatureTiles.CAVE) biome = FeatureTiles.CAVE_DEEP;
                    }
                    freq.addTo(biome, 1);
                    open++;
                }
            }
        }
        return open < MIN_OPEN ? null : TileDetectorBase.mostFrequent(freq);
    }

    public static void clearCache() {
        BIOMES.clear();
    }

    private static ResourceLocation biome(ChunkAccess chunk, int x, int quartY, int z) {
        var holder = chunk.getNoiseBiome(QuartPos.fromBlock(x), quartY, QuartPos.fromBlock(z));
        var id = BIOMES.get(holder);
        if (id == null) {
            id = tileOf(holder);
            BIOMES.put(holder, id);
        }
        return id;
    }

    /** Наземный биом на глубине (plains и т.п.) — общий тайл, иначе подземелье рисовалось бы лугами. */
    private static ResourceLocation tileOf(Holder<Biome> holder) {
        var key = holder.unwrapKey().orElse(null);
        if (key == null) return FeatureTiles.CAVE;
        var cave = holder.is(ConventionalTags.Biomes.IS_UNDERGROUND) || holder.is(ConventionalTags.Biomes.IS_CAVE)
                || key == Biomes.LUSH_CAVES || key == Biomes.DRIPSTONE_CAVES || key == Biomes.DEEP_DARK;
        return cave ? key.location() : FeatureTiles.CAVE;
    }
}
