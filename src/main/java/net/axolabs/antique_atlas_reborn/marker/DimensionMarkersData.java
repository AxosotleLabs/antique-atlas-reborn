package net.axolabs.antique_atlas_reborn.marker;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.AbstractCollection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

// все обращения — с главного потока своей стороны (сервер / клиент), синхронизация не нужна
public class DimensionMarkersData {
    private final MarkersData parent;
    private final ResourceKey<Level> world;
    private final Long2ObjectOpenHashMap<List<Marker>> buckets = new Long2ObjectOpenHashMap<>();
    private final Collection<Marker> values = new Values();
    private int size = 0;


    public DimensionMarkersData(MarkersData parent, ResourceKey<Level> world) {
        this.parent = parent;
        this.world = world;
    }

    public static int toBucket(int chunkCoord) {
        return Math.floorDiv(chunkCoord, MarkersData.CHUNK_STEP);
    }

    public ResourceKey<Level> getWorld() {
        return world;
    }

    /** Координаты — бакеты (чанк / {@link MarkersData#CHUNK_STEP}). Может вернуть null. */
    public @Nullable List<Marker> getMarkersAtChunk(int bucketX, int bucketZ) {
        return buckets.get(ChunkPos.asLong(bucketX, bucketZ));
    }

    public void insertMarker(Marker marker) {
        insert(marker);
        parent.setDirty();
    }

    public boolean removeMarker(Marker marker) {
        long key = bucketKey(marker);
        var list = buckets.get(key);
        if (list == null || !list.remove(marker)) return false;
        if (list.isEmpty()) buckets.remove(key);
        size--;
        parent.setDirty();
        return true;
    }

    /** Неизменяемый вид. */
    public Collection<Marker> getAllMarkers() {
        return values;
    }

    // список бакета упорядочен по Z, чтобы южные метки рисовались поверх северных
    void insert(Marker marker) {
        var list = buckets.computeIfAbsent(bucketKey(marker), k -> new ArrayList<>(4));
        int i = list.size();
        while (i > 0 && list.get(i - 1).getZ() > marker.getZ()) i--;
        list.add(i, marker);
        size++;
    }

    private static long bucketKey(Marker marker) {
        return ChunkPos.asLong(toBucket(marker.getChunkX()), toBucket(marker.getChunkZ()));
    }

    private class Values extends AbstractCollection<Marker> {
        @Override
        public Iterator<Marker> iterator() {
            return new Iterator<>() {
                private final Iterator<List<Marker>> lists = buckets.values().iterator();
                private Iterator<Marker> current = Collections.emptyIterator();

                @Override
                public boolean hasNext() {
                    while (!current.hasNext()) {
                        if (!lists.hasNext()) return false;
                        current = lists.next().iterator();
                    }
                    return true;
                }

                @Override
                public Marker next() {
                    if (!hasNext()) throw new NoSuchElementException();
                    return current.next();
                }
            };
        }

        @Override
        public int size() {
            return size;
        }
    }
}
