package net.axolabs.antique_atlas_reborn.data.scanning;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.util.ConventionalTags;
import net.axolabs.antique_atlas_reborn.util.FeatureTiles;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TileDetectorBase implements ITileDetector {
    private static final int PRIORITY_RAVINE = 12;
    private static final int PRIORITY_WATER_POOL = 4;
    private static final int PRIORITY_LAVA_POOL = 6;
    private static final int RAVINE_MIN_DEPTH = 7;

    // биомы хранятся сеткой 4x4, поэтому столбцы через один дают тот же результат в 4 раза дешевле
    protected static final int SAMPLE_START = 1;
    protected static final int SAMPLE_STEP = 2;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final TileHeightType[] HEIGHT_TYPES = TileHeightType.values();

    /** Кэш на холдер биома: id, id по высотам, приоритет и теги. Чистится при остановке сервера. */
    private static final Map<Holder<Biome>, BiomeInfo> BIOMES = new ConcurrentHashMap<>();

    /** По какой карте высот берётся поверхность столбца. */
    private final Heightmap.Types heightmap;


    public TileDetectorBase() {
        this(Heightmap.Types.MOTION_BLOCKING);
    }

    protected TileDetectorBase(Heightmap.Types heightmap) {
        this.heightmap = heightmap;
    }

    /** Уровень моря, от которого считаются высоты тайлов и овраги. */
    protected int getSeaLevel(Level level) {
        return level.getSeaLevel();
    }

    @Override
    public int getScanRadius() {
        return AtlasConfig.SCAN_RADIUS.get();
    }

    @Override
    public @Nullable ResourceLocation getBiomeID(Level level, ChunkAccess chunk) {
        boolean ponds = AtlasConfig.DO_SCAN_PONDS.get();
        boolean ravines = AtlasConfig.DO_SCAN_RAVINES.get();
        int seaLevel = getSeaLevel(level);
        int minY = chunk.getMinBuildHeight();
        var freq = new Object2IntOpenHashMap<ResourceLocation>(8);

        for (int z = SAMPLE_START; z < 16; z += SAMPLE_STEP) {
            for (int x = SAMPLE_START; x < 16; x += SAMPLE_STEP) {
                int top = chunk.getHeight(heightmap, x, z);
                var biome = biome(chunk, x, Math.max(top, minY), z);

                if (top >= minY) {
                    if (ponds) {
                        var state = blockAt(chunk, x, top, z);
                        if (state.is(Blocks.WATER)) {
                            freq.addTo(biome.swamp() ? FeatureTiles.SWAMP_WATER : FeatureTiles.WATER, PRIORITY_WATER_POOL);
                            continue;
                        }
                        if (state.is(Blocks.LAVA)) {
                            freq.addTo(FeatureTiles.LAVA, PRIORITY_LAVA_POOL);
                            continue;
                        }
                    }
                    if (ravines && top < seaLevel - RAVINE_MIN_DEPTH) {
                        freq.addTo(FeatureTiles.RAVINE, PRIORITY_RAVINE);
                        continue;
                    }
                }

                freq.addTo(biome.byHeight()[TileHeightType.fromY(top, seaLevel).ordinal()], biome.priority());
            }
        }
        return mostFrequent(freq);
    }

    public static void clearCache() {
        BIOMES.clear();
    }

    /** Биом в локальной блочной позиции чанка (getNoiseBiome ждёт QUART-координаты). */
    protected static BiomeInfo biome(ChunkAccess chunk, int x, int y, int z) {
        var holder = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
        var info = BIOMES.get(holder);
        if (info == null) {
            info = BiomeInfo.of(holder);
            BIOMES.put(holder, info);
        }
        return info;
    }

    /** Блок в локальной позиции чанка напрямую из секции, без BlockPos. */
    protected static BlockState blockAt(ChunkAccess chunk, int x, int y, int z) {
        int index = chunk.getSectionIndex(y);
        if (index < 0 || index >= chunk.getSectionsCount()) return AIR;
        var section = chunk.getSection(index);
        return section.hasOnlyAir() ? AIR : section.getBlockState(x, y & 15, z);
    }

    protected static @Nullable ResourceLocation mostFrequent(Object2IntOpenHashMap<ResourceLocation> freq) {
        ResourceLocation best = null;
        int bestCount = 0;
        for (var it = freq.object2IntEntrySet().fastIterator(); it.hasNext(); ) {
            Object2IntMap.Entry<ResourceLocation> e = it.next();
            if (e.getIntValue() <= bestCount) continue;
            bestCount = e.getIntValue();
            best = e.getKey();
        }
        return best;
    }

    protected record BiomeInfo(ResourceLocation id, ResourceLocation[] byHeight, int priority,
                               boolean swamp, boolean nether, boolean isVoid) {

        static BiomeInfo of(Holder<Biome> holder) {
            var id = holder.unwrapKey().map(k -> k.location()).orElse(FeatureTiles.EMPTY);
            var byHeight = new ResourceLocation[HEIGHT_TYPES.length];
            for (var type : HEIGHT_TYPES) {
                byHeight[type.ordinal()] = id == FeatureTiles.EMPTY ? id
                        : ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_" + type.getName());
            }
            int priority;
            if (holder.is(BiomeTags.IS_OCEAN) || holder.is(BiomeTags.IS_RIVER) || holder.is(BiomeTags.IS_DEEP_OCEAN)) priority = 4;
            else if (holder.is(BiomeTags.IS_BEACH)) priority = 3;
            else priority = 1;
            return new BiomeInfo(id, byHeight, priority, holder.is(ConventionalTags.Biomes.IS_SWAMP), holder.is(BiomeTags.IS_NETHER), holder.is(Biomes.THE_VOID));
        }
    }
}
