package net.axolabs.antique_atlas_reborn.structure;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.data.AtlasData;
import net.axolabs.antique_atlas_reborn.network.s2c.DiscoveredStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.util.StructureUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Замена Surveyor: сервер сам достаёт старты структур из просканированных атласом чанков
 * и рассылает сводки всем. Тайлы структур клиент показывает в разведанных своим атласом чанках,
 * а метки — только у структур, к которым игрок подходил с этим атласом ({@link #discoverNear}).
 */
public class StructureDataHandler {
    private static final String DATA_KEY = "atlas_structures";

    // проверяем и уже разведанные чанки, иначе структуры из старых миров не нашлись бы никогда
    private final Map<ResourceKey<Level>, LongOpenHashSet> checked = new HashMap<>();


    public StructureData getServerData(MinecraftServer server) {
        return StructureData.TYPE.computeIfAbsent(server.overworld().getDataStorage(), DATA_KEY);
    }

    /** Чанк в радиусе атласа (разведанный или нет). Главный поток. */
    public void checkChunk(ServerLevel level, int chunkX, int chunkZ) {
        var set = checked.computeIfAbsent(level.dimension(), d -> new LongOpenHashSet());
        if (set.contains(ChunkPos.asLong(chunkX, chunkZ))) return;
        var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk != null) onChunkScanned(level, chunk);
    }

    private void onChunkScanned(ServerLevel level, LevelChunk chunk) {
        checked.computeIfAbsent(level.dimension(), d -> new LongOpenHashSet()).add(chunk.getPos().toLong());
        var starts = chunk.getAllStarts();
        if (starts.isEmpty()) return;

        var data = getServerData(level.getServer());
        var dimension = level.dimension();
        var chunkPos = chunk.getPos().toLong();
        ArrayList<StructureSummary> added = null;
        for (var entry : starts.entrySet()) {
            var start = entry.getValue();
            if (!start.isValid()) continue;
            var id = StructureUtil.getId(level, entry.getKey());
            if (id == null || data.has(dimension, id, chunkPos)) continue;

            var summary = StructureUtil.summarize(level, entry.getKey(), start);
            if (summary == null || !data.add(dimension, summary)) continue;
            if (added == null) added = new ArrayList<>();
            added.add(summary);
        }
        if (added != null) new PutStructuresS2CPacket(dimension, added).sendToAll();
    }

    /**
     * Открывает в атласе структуры, до box которых от игрока не больше {@link AtlasConfig#STRUCTURE_DISCOVERY_RADIUS} блоков.
     * Смотрит только регионы индекса, задевающие куб радиуса. Вызывается на каждом скане атласа.
     */
    public void discoverNear(int atlasId, AtlasData atlasData, ServerPlayer player) {
        var data = getServerData(((ServerLevel) player.level()).getServer());
        if (data.isEmpty()) return;

        var dimension = player.level().dimension();
        var worldData = atlasData.getWorldData(dimension);
        int radius = AtlasConfig.STRUCTURE_DISCOVERY_RADIUS.get();
        double radiusSqr = (double) radius * radius;
        double x = player.getX(), y = player.getY(), z = player.getZ();
        int bx = Mth.floor(x), bz = Mth.floor(z);
        int minRx = (bx - radius) >> StructureData.REGION_SHIFT, maxRx = (bx + radius) >> StructureData.REGION_SHIFT;
        int minRz = (bz - radius) >> StructureData.REGION_SHIFT, maxRz = (bz + radius) >> StructureData.REGION_SHIFT;

        ArrayList<StructureSummary.Key> discovered = null;
        for (int rx = minRx; rx <= maxRx; rx++) {
            for (int rz = minRz; rz <= maxRz; rz++) {
                var region = data.getRegion(dimension, rx, rz);
                if (region == null) continue;
                for (int i = 0, n = region.size(); i < n; i++) {
                    var summary = region.get(i);
                    if (distanceSqr(summary.box(), x, y, z) > radiusSqr) continue;
                    // структура в нескольких регионах — второй раз discoverStructure вернёт false
                    if (!worldData.discoverStructure(summary.structure(), summary.startChunk())) continue;
                    if (discovered == null) discovered = new ArrayList<>();
                    discovered.add(summary.key());
                }
            }
        }
        if (discovered != null) atlasData.sendToSyncedPlayers(new DiscoveredStructuresS2CPacket(atlasId, dimension, discovered));
    }

    /** Квадрат расстояния от точки до box (0 внутри). Блоки box включительные: дальняя грань — max + 1. */
    private static double distanceSqr(BoundingBox box, double x, double y, double z) {
        double dx = Math.max(0, Math.max(box.minX() - x, x - (box.maxX() + 1)));
        double dy = Math.max(0, Math.max(box.minY() - y, y - (box.maxY() + 1)));
        double dz = Math.max(0, Math.max(box.minZ() - z, z - (box.maxZ() + 1)));
        return dx * dx + dy * dy + dz * dz;
    }

    public void onLevelUnload(ResourceKey<Level> dimension) {
        checked.remove(dimension);
    }

    public void onServerStopped() {
        checked.clear();
    }

    public void onPlayerLogin(ServerPlayer player) {
        var data = getServerData(((ServerLevel) player.level()).getServer());
        if (!data.isEmpty()) data.syncToPlayer(player);
    }
}
