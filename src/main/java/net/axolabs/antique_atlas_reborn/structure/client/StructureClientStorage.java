package net.axolabs.antique_atlas_reborn.structure.client;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Клиентское хранилище найденных структур: сводки по измерениям и то, что из них построено
 * (тайлы-оверлеи, метки и метки волшебного атласа). Вызывается с главного клиентского потока.
 */
public final class StructureClientStorage {
    private static final Map<ResourceKey<Level>, DimensionStructures> DIMENSIONS = new HashMap<>();


    private StructureClientStorage() {
    }

    /** Сервер прислал новые (или все при входе) структуры этого измерения. */
    public static void add(ResourceKey<Level> dimension, Collection<StructureSummary> structures) {
        var data = DIMENSIONS.computeIfAbsent(dimension, d -> new DimensionStructures());
        for (var summary : structures) {
            if (data.summaries.putIfAbsent(summary.key(), summary) == null) data.resolve(summary);
        }
    }

    /** Подключение/отключение от сервера. */
    public static void clear() {
        DIMENSIONS.clear();
    }

    /** Ресурспаки перезагрузились — пересобрать тайлы и метки из сохранённых сводок. */
    public static void rebuild() {
        DIMENSIONS.values().forEach(DimensionStructures::rebuild);
    }

    /** Тайлы структур измерения, ключ — ChunkPos.asLong. */
    public static @Nullable Long2ObjectMap<TileTexture> getTiles(@Nullable ResourceKey<Level> dimension) {
        var data = dimension == null ? null : DIMENSIONS.get(dimension);
        return data == null || data.tiles.isEmpty() ? null : data.tiles;
    }

    public static List<StructureMarker> getMarkers(@Nullable ResourceKey<Level> dimension) {
        return getMarkers(dimension, false);
    }

    /** На волшебном атласе — без меток структур, у которых есть волшебная метка (она рисуется вместо них). */
    public static List<StructureMarker> getMarkers(@Nullable ResourceKey<Level> dimension, boolean magic) {
        var data = dimension == null ? null : DIMENSIONS.get(dimension);
        if (data == null) return List.of();
        return magic ? data.nonMagicMarkers : data.markers;
    }

    public static List<MagicMarker> getMagicMarkers(@Nullable ResourceKey<Level> dimension) {
        var data = dimension == null ? null : DIMENSIONS.get(dimension);
        return data == null ? List.of() : data.magicMarkers;
    }

    private static final class DimensionStructures {
        final Map<StructureSummary.Key, StructureSummary> summaries = new LinkedHashMap<>();
        final Long2ObjectOpenHashMap<TileTexture> tiles = new Long2ObjectOpenHashMap<>();
        final Long2IntOpenHashMap priorities = new Long2IntOpenHashMap();
        final List<StructureMarker> markers = new ArrayList<>();
        final List<StructureMarker> nonMagicMarkers = new ArrayList<>();
        final List<MagicMarker> magicMarkers = new ArrayList<>();

        void resolve(StructureSummary summary) {
            var marker = StructureTileProviders.getInstance().resolve(summary, tiles, priorities);
            var magic = MagicMapIcons.getInstance().resolve(summary);
            if (marker != null) {
                markers.add(marker);
                if (magic == null) nonMagicMarkers.add(marker);
            }
            if (magic != null) magicMarkers.add(magic);
        }

        void rebuild() {
            tiles.clear();
            priorities.clear();
            markers.clear();
            nonMagicMarkers.clear();
            magicMarkers.clear();
            summaries.values().forEach(this::resolve);
        }
    }
}
