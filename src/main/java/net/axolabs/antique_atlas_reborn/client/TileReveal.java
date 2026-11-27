package net.axolabs.antique_atlas_reborn.client;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Время появления новых тайлов на клиенте — для анимации «проявления чернил».
 * Тайлы, пришедшие пачкой при входе, сюда не попадают и рисуются сразу.
 */
public final class TileReveal {
    public static final long DURATION = 600;

    private static final Map<ResourceKey<Level>, Long2LongOpenHashMap> REVEALED = new HashMap<>();


    private TileReveal() {
    }

    public static void onRevealed(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        REVEALED.computeIfAbsent(dimension, d -> new Long2LongOpenHashMap()).put(ChunkPos.asLong(chunkX, chunkZ), Util.getMillis());
    }

    public static @Nullable Long2LongOpenHashMap get(@Nullable ResourceKey<Level> dimension) {
        var map = dimension == null ? null : REVEALED.get(dimension);
        return map == null || map.isEmpty() ? null : map;
    }

    /** 0..1 со сглаживанием; отыгравшие тайлы удаляются из карты. */
    public static float progress(Long2LongOpenHashMap revealed, int chunkX, int chunkZ, long now) {
        var key = ChunkPos.asLong(chunkX, chunkZ);
        if (!revealed.containsKey(key)) return 1;
        var t = (now - revealed.get(key)) / (float) DURATION;
        if (t >= 1) {
            revealed.remove(key);
            return 1;
        }
        if (t <= 0) return 0;
        return t * t * (3 - 2 * t);
    }

    public static void clear() {
        REVEALED.clear();
    }
}
