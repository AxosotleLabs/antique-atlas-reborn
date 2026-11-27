package net.axolabs.antique_atlas_reborn.util;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Слой пещер измерения — отдельный WorldData атласа под синтетическим ключом
 * {@code antique_atlas_reborn:caves/<ns>/<path>}. Ключ не регистрируется как мир: это только имя
 * для AtlasData, синка и browsing position. Какие измерения имеют слой — задаёт датапак
 * ({@code data/<ns>/antique_atlas_reborn/cave_dimensions.json}), см. CaveDimensionsLoader.
 */
public final class CaveLayers {
    private static final String PREFIX = "caves/";
    /** На сколько блоков поверхность (WORLD_SURFACE) должна быть выше головы. */
    public static final int UNDERGROUND_DEPTH = 8;
    /** Небесный свет у головы ниже этого — неба не видно (кроны деревьев и навесы гасят его мало). */
    private static final int MAX_SKY_LIGHT = 8;
    private static final int MAX_ROOF_SCAN = 96;

    private static final Map<ResourceKey<Level>, ResourceKey<Level>> CAVES = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, ResourceKey<Level>> BASES = new ConcurrentHashMap<>();

    /** Список с сервера (датапак). Заменяется целиком — читатели на других потоках видят старый или новый. */
    private static volatile Set<ResourceKey<Level>> server = Set.of();
    /** Клиентская копия из пакета: в одиночной игре не делит объект с серверным потоком. */
    private static volatile Set<ResourceKey<Level>> client = Set.of();


    private CaveLayers() {
    }

    /** Ключ слоя пещер измерения dim. */
    public static ResourceKey<Level> of(ResourceKey<Level> dim) {
        var caves = CAVES.get(dim);
        if (caves != null) return caves;
        var location = dim.location();
        caves = ResourceKey.create(Registries.DIMENSION,
                AntiqueAtlasReborn.prefix(PREFIX + location.getNamespace() + "/" + location.getPath()));
        CAVES.put(dim, caves);
        BASES.put(caves, dim);
        return caves;
    }

    public static boolean isCaves(ResourceKey<Level> key) {
        var location = key.location();
        return location.getNamespace().equals(AntiqueAtlasReborn.MODID) && location.getPath().startsWith(PREFIX);
    }

    /** Реальное измерение слоя; для обычного измерения — оно само. */
    public static ResourceKey<Level> baseOf(ResourceKey<Level> key) {
        var base = BASES.get(key);
        if (base != null) return base;
        if (!isCaves(key)) return key;

        var rest = key.location().getPath().substring(PREFIX.length());
        int slash = rest.indexOf('/');
        if (slash <= 0 || slash == rest.length() - 1) return key;
        var location = ResourceLocation.tryBuild(rest.substring(0, slash), rest.substring(slash + 1));
        if (location == null) return key;
        base = ResourceKey.create(Registries.DIMENSION, location);
        BASES.put(key, base);
        CAVES.put(base, key);
        return base;
    }

    public static boolean hasCaves(ResourceKey<Level> dim, boolean clientSide) {
        return (clientSide ? client : server).contains(dim);
    }

    /** Слой пещер у измерения есть и включён настройкой doMapCaves. */
    public static boolean isMapped(Level level) {
        return AtlasConfig.DO_MAP_CAVES.get() && hasCaves(level.dimension(), level.isClientSide());
    }

    public static Set<ResourceKey<Level>> getServerDimensions() {
        return server;
    }

    public static void setServerDimensions(Collection<ResourceKey<Level>> dimensions) {
        server = Set.copyOf(dimensions);
    }

    public static void setClientDimensions(Collection<ResourceKey<Level>> dimensions) {
        client = Set.copyOf(dimensions);
    }

    public static void clearClient() {
        client = Set.of();
    }

    /**
     * Сущность под землёй: поверхность столбца выше головы хотя бы на {@link #UNDERGROUND_DEPTH}
     * и небесного света у головы почти нет. Чанк не грузится — нет чанка, значит не под землёй.
     * @param pos переиспользуемая позиция вызывающего (без аллокаций в горячих путях)
     */
    public static boolean isUnderground(Level level, Entity entity, BlockPos.MutableBlockPos pos) {
        int x = entity.getBlockX(), z = entity.getBlockZ();
        var chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        if (chunk == null) return false;
        int head = Mth.floor(entity.getEyeY());
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        if (surface - head < UNDERGROUND_DEPTH) return false;

        // над головой должна быть порода: кроны и стволы (густой лес, Сумеречный лес) пещерой не считаются.
        // Карта высот без листвы есть только на сервере, поэтому столбец проверяется вручную — так же на клиенте
        int top = Math.min(surface, head + MAX_ROOF_SCAN);
        int rock = Integer.MIN_VALUE;
        for (int y = top; y > head; y--) {
            var state = chunk.getBlockState(pos.set(x, y, z));
            if (BlockUtil.blocksMotion(state) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
                rock = y;
                break;
            }
        }
        if (rock - head < UNDERGROUND_DEPTH) return false;
        return level.getBrightness(LightLayer.SKY, pos.set(x, head, z)) < MAX_SKY_LIGHT;
    }
}
