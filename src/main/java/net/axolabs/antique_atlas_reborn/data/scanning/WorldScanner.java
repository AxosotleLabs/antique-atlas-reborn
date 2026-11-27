package net.axolabs.antique_atlas_reborn.data.scanning;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.data.AtlasData;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.network.s2c.DimensionUpdateS2CPacket;
import net.axolabs.antique_atlas_reborn.texture.TileInfo;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Сканер мира. Главный поток выбирает чанки (только загруженные, ближние первыми) и отдаёт их в фон,
 * фон читает LevelChunk и определяет тайлы, результат применяется на главном потоке в {@link #applyResults()}.
 * На каждого игрока — не больше одной задачи в полёте на слой.
 * <p>
 * Под землёй (см. {@link CaveLayers#isUnderground}) дополнительно пишется слой пещер измерения — своё
 * состояние скана, свой радиус ({@link AtlasConfig#CAVE_SCAN_RADIUS}), срез вокруг высоты ног игрока.
 */
public class WorldScanner {
    private static final int MAX_CHUNKS_PER_TASK = 128;
    /** Полоса высоты для холостого прохода слоя пещер: 4 блока, меньше высоты среза. */
    private static final int CAVE_BAND_SHIFT = 2;

    // разбор биомов — чистый CPU: виртуальные потоки сели бы на общий пул размером с число ядер
    // и отнимали бы ядра у генерации чанков. Отдельные 1-2 фоновых потока с низким приоритетом.
    private static final int THREADS = Math.max(1, Math.min(2, Runtime.getRuntime().availableProcessors() / 4));

    private final ExecutorService executor = Executors.newFixedThreadPool(THREADS, new ScannerThreads());

    private final Map<ResourceKey<Level>, ITileDetector> detectors = new HashMap<>();
    private final ITileDetector defaultDetector = new TileDetectorBase();
    private final TileDetectorCaves caveDetector = new TileDetectorCaves();

    private final Map<UUID, ScanState> states = new HashMap<>();
    private final Map<UUID, ScanState> caveStates = new HashMap<>();
    private final BlockPos.MutableBlockPos undergroundPos = new BlockPos.MutableBlockPos();
    private final Queue<ScanResult> results = new ConcurrentLinkedQueue<>();
    private final Int2ObjectOpenHashMap<int[]> offsetsByRadius = new Int2ObjectOpenHashMap<>();

    /** Меняется при остановке сервера: результаты старых задач выбрасываются. */
    private int generation;
    /** Сколько неизвестных, но ещё не загруженных чанков встретил последний collect. */
    private int unloadedUnknown;


    public WorldScanner() {
        detectors.put(Level.OVERWORLD, defaultDetector);
        detectors.put(Level.NETHER, new TileDetectorNether());
        detectors.put(Level.END, new TileDetectorEnd());
        detectors.put(TileDetectorTwilight.DIMENSION, new TileDetectorTwilight());
    }

    public void setDetector(ResourceKey<Level> world, ITileDetector detector) {
        detectors.put(world, detector);
    }

    /** Атлас активен у игрока (главная/вторая рука или Curios). Вызывается каждый тик. */
    public void tick(int atlasId, AtlasData data, ServerPlayer player) {
        var level = (ServerLevel) player.level();
        int interval = Math.max(1, (int) Math.round(AtlasConfig.NEW_SCAN_INTERVAL.get() * 20));
        if (level.getGameTime() % interval != 0) return;

        // до проверок занятости и холостого прохода: игрок мог подойти к структуре, не меняя чанка
        AtlasStorage.STRUCTURES.discoverNear(atlasId, data, player);

        if (CaveLayers.isMapped(level) && CaveLayers.isUnderground(level, player, undergroundPos)) {
            tickCaves(atlasId, data, player);
        }

        var state = state(states, player);
        if (state.busy) return;

        var dim = level.dimension();
        if (state.atlasId != atlasId || state.dimension != dim) state.reset(atlasId, dim);

        if (!state.rescanning && AtlasConfig.DO_RESCAN.get() && ++state.scans >= AtlasConfig.RESCAN_RATE.get()) {
            state.scans = 0;
            state.rescanning = true;
            state.cursor = 0;
        }

        // игрок стоит в том же чанке, и в прошлый раз вокруг не осталось ничего неизвестного — проход холостой
        var center = player.chunkPosition().toLong();
        if (!state.rescanning && state.idle && state.center == center) return;

        var chunks = new ArrayList<LevelChunk>();
        var radius = detector(dim).getScanRadius();
        int end = collect(atlasId, data, player, dim, radius, true, state.rescanning, state.rescanning ? state.cursor : 0, MAX_CHUNKS_PER_TASK, chunks);
        if (state.rescanning) {
            state.cursor = end;
            if (end >= offsets(radius).length) state.rescanning = false;
        }
        state.center = center;
        state.idle = chunks.isEmpty() && unloadedUnknown == 0 && !state.rescanning;

        if (chunks.isEmpty()) return;
        state.busy = submit(player.getUUID(), false, atlasId, data, level, dim, surfaceTiler(detector(dim), level), chunks);
    }

    /**
     * Слой пещер. Сплошные на этой высоте чанки остаются без тайла и «неизвестными», поэтому холостой проход
     * считается по чанку и полосе высоты игрока: пока он стоит на месте, те же чанки заново не читаются.
     */
    private void tickCaves(int atlasId, AtlasData data, ServerPlayer player) {
        var state = state(caveStates, player);
        if (state.busy) return;

        var level = (ServerLevel) player.level();
        var layer = CaveLayers.of(level.dimension());
        if (state.atlasId != atlasId || state.dimension != layer) state.reset(atlasId, layer);

        if (!state.rescanning && AtlasConfig.DO_RESCAN.get() && ++state.scans >= AtlasConfig.RESCAN_RATE.get()) {
            state.scans = 0;
            state.rescanning = true;
            state.cursor = 0;
        }

        var center = player.chunkPosition().toLong();
        int y = player.getBlockY();
        int band = y >> CAVE_BAND_SHIFT;
        if (!state.rescanning && state.idle && state.center == center && state.band == band) return;

        var chunks = new ArrayList<LevelChunk>();
        var radius = AtlasConfig.CAVE_SCAN_RADIUS.get();
        int end = collect(atlasId, data, player, layer, radius, false, state.rescanning, state.rescanning ? state.cursor : 0, MAX_CHUNKS_PER_TASK, chunks);
        if (state.rescanning) {
            state.cursor = end;
            if (end >= offsets(radius).length) state.rescanning = false;
        }
        state.center = center;
        state.band = band;
        state.idle = unloadedUnknown == 0 && !state.rescanning;

        if (chunks.isEmpty()) return;
        var detector = caveDetector;
        state.busy = submit(player.getUUID(), true, atlasId, data, level, layer, chunk -> detector.getBiomeID(chunk, y), chunks);
    }

    private static ScanState state(Map<UUID, ScanState> states, ServerPlayer player) {
        var state = states.get(player.getUUID());
        if (state == null) {
            state = new ScanState();
            states.put(player.getUUID(), state);
        }
        return state;
    }

    private static ChunkTiler surfaceTiler(ITileDetector detector, ServerLevel level) {
        return chunk -> detector.getBiomeID(level, chunk);
    }

    /** Полный скан радиуса вокруг игрока без лимита (новый атлас). */
    public void scanAll(int atlasId, AtlasData data, ServerPlayer player) {
        var level = (ServerLevel) player.level();
        var dim = level.dimension();
        var chunks = new ArrayList<LevelChunk>();
        collect(atlasId, data, player, dim, detector(dim).getScanRadius(), true, true, 0, Integer.MAX_VALUE, chunks);
        if (!chunks.isEmpty()) submit(null, false, atlasId, data, level, dim, surfaceTiler(detector(dim), level), chunks);
    }

    /** Применяет готовые результаты фона. Главный поток, конец серверного тика. */
    public void applyResults() {
        ScanResult result;
        while ((result = results.poll()) != null) {
            if (result.generation != generation) continue;
            if (result.owner != null) {
                var state = (result.caves ? caveStates : states).get(result.owner);
                if (state != null) state.busy = false;
            }
            apply(result.atlasId, result.data, result.dimension, result.tiles);
        }
    }

    public void onPlayerLogout(UUID player) {
        states.remove(player);
        caveStates.remove(player);
    }

    public void onLevelUnload(ResourceKey<Level> dimension) {
        states.values().removeIf(s -> s.dimension == dimension && !s.busy);
        var caves = CaveLayers.of(dimension);
        caveStates.values().removeIf(s -> s.dimension == caves && !s.busy);
    }

    public void onServerStopped() {
        generation++;
        states.clear();
        caveStates.clear();
        results.clear();
        TileDetectorBase.clearCache();
        TileDetectorCaves.clearCache();
    }

    /**
     * Собирает загруженные чанки для анализа, начиная с offsetIndex. Глобальные тайлы применяются сразу
     * (только на поверхности: у слоя пещер их нет, как и структур).
     * @param dim измерение игрока или его слой пещер
     * @return индекс смещения, на котором остановились
     */
    private int collect(int atlasId, AtlasData data, ServerPlayer player, ResourceKey<Level> dim, int radius,
                        boolean surface, boolean includeKnown, int offsetIndex, int limit, List<LevelChunk> out) {
        var level = (ServerLevel) player.level();
        var offsets = offsets(radius);
        var worldData = data.getWorldData(dim);
        var globals = surface ? AtlasStorage.GLOBAL_TILES.getData(level) : null;
        var source = level.getChunkSource();
        int cx = SectionPos.blockToSectionCoord(player.getBlockX());
        int cz = SectionPos.blockToSectionCoord(player.getBlockZ());
        List<TileInfo> changed = null;
        unloadedUnknown = 0;

        int i = offsetIndex;
        for (; i < offsets.length && out.size() < limit; i += 2) {
            int x = cx + offsets[i], z = cz + offsets[i + 1];
            if (surface) AtlasStorage.STRUCTURES.checkChunk(level, x, z);
            if (!includeKnown && worldData.hasTileAt(x, z)) continue;

            var global = globals == null || globals.isEmpty() ? null : globals.getTile(x, z);
            if (global != null) {
                if (global.equals(worldData.getTile(x, z))) continue;
                worldData.setTile(x, z, global);
                if (changed == null) changed = new ArrayList<>();
                changed.add(new TileInfo(x, z, global));
                continue;
            }

            var chunk = source.getChunkNow(x, z);
            if (chunk != null) {
                out.add(chunk);
            } else if (!worldData.hasTileAt(x, z)) {
                unloadedUnknown++;
            }
        }

        if (changed != null) data.sendToSyncedPlayers(new DimensionUpdateS2CPacket(atlasId, dim, changed));
        return i;
    }

    private boolean submit(@Nullable UUID owner, boolean caves, int atlasId, AtlasData data, ServerLevel level,
                           ResourceKey<Level> dim, ChunkTiler tiler, List<LevelChunk> chunks) {
        int gen = generation;
        try {
            CompletableFuture.supplyAsync(() -> analyze(tiler, chunks), executor).whenComplete((tiles, error) -> {
                if (error != null) AntiqueAtlasReborn.LOGGER.error("Ошибка сканирования атласа #{} ({})", atlasId, dim.location(), error);
                results.add(new ScanResult(gen, owner, caves, atlasId, data, dim, tiles == null ? List.of() : tiles));
            });
            return true;
        } catch (RejectedExecutionException e) {
            return false;
        }
    }

    /** Фоновый поток: только чтение загруженных чанков. */
    private static List<TileInfo> analyze(ChunkTiler tiler, List<LevelChunk> chunks) {
        var tiles = new ArrayList<TileInfo>(chunks.size());
        for (var chunk : chunks) {
            var id = tiler.tile(chunk);
            if (id == null) continue;
            var pos = chunk.getPos();
            tiles.add(new TileInfo(pos.x, pos.z, id));
        }
        return tiles;
    }

    private static void apply(int atlasId, AtlasData data, ResourceKey<Level> dim, List<TileInfo> tiles) {
        if (tiles.isEmpty()) return;
        var worldData = data.getWorldData(dim);
        List<TileInfo> changed = null;
        for (var tile : tiles) {
            if (tile.id().equals(worldData.getTile(tile.x(), tile.z()))) continue;
            worldData.setTile(tile.x(), tile.z(), tile.id());
            if (changed == null) changed = new ArrayList<>();
            changed.add(tile);
        }
        if (changed != null) data.sendToSyncedPlayers(new DimensionUpdateS2CPacket(atlasId, dim, changed));
    }

    private ITileDetector detector(ResourceKey<Level> world) {
        var detector = detectors.get(world);
        return detector == null ? defaultDetector : detector;
    }

    /** Смещения (dx, dz) в круге радиуса, отсортированные по расстоянию от центра. */
    private int[] offsets(int radius) {
        var cached = offsetsByRadius.get(radius);
        if (cached != null) return cached;

        var list = new ArrayList<int[]>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) list.add(new int[]{dx, dz});
            }
        }
        list.sort(Comparator.comparingInt(p -> p[0] * p[0] + p[1] * p[1]));
        var offsets = new int[list.size() * 2];
        for (int i = 0; i < list.size(); i++) {
            offsets[i * 2] = list.get(i)[0];
            offsets[i * 2 + 1] = list.get(i)[1];
        }
        offsetsByRadius.put(radius, offsets);
        return offsets;
    }

    private static final class ScanState {
        int atlasId = Integer.MIN_VALUE;
        ResourceKey<Level> dimension;
        boolean busy;
        boolean rescanning;
        boolean idle;
        long center;
        /** Полоса высоты игрока (только слой пещер). */
        int band;
        int scans;
        int cursor;

        void reset(int atlasId, ResourceKey<Level> dimension) {
            this.atlasId = atlasId;
            this.dimension = dimension;
            this.rescanning = false;
            this.idle = false;
            this.scans = 0;
            this.cursor = 0;
        }
    }

    private record ScanResult(int generation, @Nullable UUID owner, boolean caves, int atlasId, AtlasData data,
                              ResourceKey<Level> dimension, List<TileInfo> tiles) {
    }

    /** Тайл одного чанка; вызывается с фонового потока. */
    @FunctionalInterface
    private interface ChunkTiler {
        @Nullable ResourceLocation tile(ChunkAccess chunk);
    }

    // свой ThreadFactory вместо Thread.ofPlatform (его нет в Java 17 для 1.20.1)
    private static final class ScannerThreads implements java.util.concurrent.ThreadFactory {
        private final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();

        @Override
        public Thread newThread(Runnable task) {
            var thread = new Thread(task, "antique-atlas-scanner-" + next.getAndIncrement());
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        }
    }
}
