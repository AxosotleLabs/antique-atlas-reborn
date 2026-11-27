package net.axolabs.antique_atlas_reborn.data;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.network.s2c.TileGroupsS2CPacket;
import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;

/**
 * Тайлы одного измерения атласа. Работает только с одного потока (главный поток сервера или клиента):
 * сканер применяет результаты на главном потоке, клиентские пакеты — через enqueueWork.
 */
public class WorldData implements ITileStorage {
    private static final int SHIFT = 4;
    private static final int MASK = TileGroup.CHUNK_STEP - 1;
    private static final String TAG_STRUCTURE_ID = "id";
    private static final String TAG_STRUCTURE_CHUNKS = "chunks";

    public final AtlasData parent;
    public final ResourceKey<Level> world;

    private final Long2ObjectOpenHashMap<TileGroup> tileGroups = new Long2ObjectOpenHashMap<>();
    private final Rect scope = new Rect();
    /** Структуры, к которым игрок подходил с этим атласом: id структуры -> чанки старта (ChunkPos.asLong). */
    private final Object2ObjectOpenHashMap<ResourceLocation, LongOpenHashSet> discoveredStructures = new Object2ObjectOpenHashMap<>();

    private int browsingX, browsingY;
    private double browsingZoom = 0.5;

    private long lastKey = Long.MIN_VALUE;
    private TileGroup lastGroup;


    public WorldData(AtlasData parent, ResourceKey<Level> world) {
        this.parent = parent;
        this.world = world;
    }

    public void setBrowsingPosition(int x, int y, double zoom) {
        loadBrowsingPosition(x, y, zoom);
        parent.setDirty();
    }

    void loadBrowsingPosition(int x, int y, double zoom) {
        this.browsingX = x;
        this.browsingY = y;
        this.browsingZoom = zoom;
        if (zoom > 0) return;
        AntiqueAtlasReborn.LOGGER.warn("Setting map zoom to invalid value of {}", zoom);
        browsingZoom = AtlasConfig.MIN_SCALE.get();
    }

    public void setBrowsingPositionTo(Entity e) {
        double zoom = AtlasConfig.DEFAULT_SCALE.get();
        setBrowsingPosition((int) Math.round(-e.getX() * zoom), (int) Math.round(-e.getZ() * zoom), zoom);
    }

    public int getBrowsingX() { return browsingX; }
    public int getBrowsingY() { return browsingY; }
    public double getBrowsingZoom() { return browsingZoom; }

    @Override
    public ResourceLocation getTile(int x, int y) {
        var group = group(x >> SHIFT, y >> SHIFT);
        return group == null ? null : group.getLocal(x & MASK, y & MASK);
    }

    @Override
    public boolean hasTileAt(int x, int y) {
        return getTile(x, y) != null;
    }

    @Override
    public void setTile(int x, int y, ResourceLocation tile) {
        if (tile == null) {
            removeTile(x, y);
            return;
        }
        int gx = x >> SHIFT, gy = y >> SHIFT;
        var group = group(gx, gy);
        if (group == null) {
            group = new TileGroup(gx << SHIFT, gy << SHIFT);
            tileGroups.put(ChunkPos.asLong(gx, gy), group);
            lastKey = ChunkPos.asLong(gx, gy);
            lastGroup = group;
        }
        group.setLocal(x & MASK, y & MASK, tile);
        scope.extendTo(x, y);
        parent.setDirty();
    }

    @Override
    public ResourceLocation removeTile(int x, int y) {
        var group = group(x >> SHIFT, y >> SHIFT);
        if (group == null) return null;
        var old = group.getLocal(x & MASK, y & MASK);
        if (old == null) return null;
        group.setLocal(x & MASK, y & MASK, null);
        parent.setDirty();
        return old;
    }

    /** Ни одного тайла (группы могут остаться пустыми после удаления). */
    public boolean isEmpty() {
        for (var group : tileGroups.values()) {
            if (!group.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public Rect getScope() {
        return scope;
    }

    public boolean isStructureDiscovered(ResourceLocation structure, long startChunk) {
        var chunks = discoveredStructures.get(structure);
        return chunks != null && chunks.contains(startChunk);
    }

    /** @return false, если структура уже была открыта. */
    public boolean discoverStructure(ResourceLocation structure, long startChunk) {
        if (!putDiscovered(structure, startChunk)) return false;
        parent.setDirty();
        return true;
    }

    public ListTag writeStructuresToNBT() {
        var list = new ListTag();
        for (var entry : discoveredStructures.object2ObjectEntrySet()) {
            if (entry.getValue().isEmpty()) continue;
            var tag = new CompoundTag();
            tag.putString(TAG_STRUCTURE_ID, entry.getKey().toString());
            tag.put(TAG_STRUCTURE_CHUNKS, new LongArrayTag(entry.getValue().toLongArray()));
            list.add(tag);
        }
        return list;
    }

    public void readStructuresFromNBT(ListTag list) {
        for (int i = 0; i < list.size(); i++) {
            var tag = NbtUtil.getCompound(list, i);
            var id = ResourceLocation.tryParse(NbtUtil.getString(tag, TAG_STRUCTURE_ID));
            if (id == null || !NbtUtil.contains(tag, TAG_STRUCTURE_CHUNKS, Tag.TAG_LONG_ARRAY)) continue;
            for (var chunk : NbtUtil.getLongArray(tag, TAG_STRUCTURE_CHUNKS)) putDiscovered(id, chunk);
        }
    }

    /** Кладёт группу целиком, перезаписывая старую (клиент, пакет TileGroupsS2CPacket). */
    public void putTileGroup(TileGroup group) {
        long key = ChunkPos.asLong(group.scope.minX >> SHIFT, group.scope.minY >> SHIFT);
        tileGroups.put(key, group);
        if (key == lastKey) lastGroup = group;
        extendTo(group);
    }

    /** Добавляет все тайлы и открытые структуры other поверх своих. */
    public void addData(WorldData other) {
        for (var entry : other.discoveredStructures.object2ObjectEntrySet()) {
            var iterator = entry.getValue().iterator();
            while (iterator.hasNext()) discoverStructure(entry.getKey(), iterator.nextLong());
        }
        for (var group : other.tileGroups.values()) {
            int minX = group.scope.minX, minY = group.scope.minY;
            for (int ly = 0; ly < TileGroup.CHUNK_STEP; ly++) {
                for (int lx = 0; lx < TileGroup.CHUNK_STEP; lx++) {
                    var tile = group.getLocal(lx, ly);
                    if (tile != null) setTile(minX + lx, minY + ly, tile);
                }
            }
        }
    }

    public ListTag writeToNBT() {
        var list = new ListTag();
        for (var group : tileGroups.values()) {
            if (group.isEmpty()) continue;
            list.add(group.writeToNBT(new CompoundTag()));
        }
        return list;
    }

    public void readFromNBT(ListTag list) {
        if (list == null) return;
        for (int i = 0; i < list.size(); i++) putTileGroup(TileGroup.fromNBT(NbtUtil.getCompound(list, i)));
    }

    /** Группы копируются: в одиночной игре пакеты не сериализуются, и клиент получил бы серверные объекты. */
    public void syncToPlayer(int atlasId, Player player) {
        if (!(player instanceof ServerPlayer sp) || tileGroups.isEmpty()) return;
        var batch = new ArrayList<TileGroup>(TileGroupsS2CPacket.TILE_GROUPS_PER_PACKET);
        for (var group : tileGroups.values()) {
            if (group.isEmpty()) continue;
            batch.add(group.copy());
            if (batch.size() < TileGroupsS2CPacket.TILE_GROUPS_PER_PACKET) continue;
            new TileGroupsS2CPacket(atlasId, world, batch).send(sp);
            batch = new ArrayList<>(TileGroupsS2CPacket.TILE_GROUPS_PER_PACKET);
        }
        if (!batch.isEmpty()) new TileGroupsS2CPacket(atlasId, world, batch).send(sp);
    }

    private TileGroup group(int gx, int gy) {
        long key = ChunkPos.asLong(gx, gy);
        if (key == lastKey) return lastGroup;
        var group = tileGroups.get(key);
        lastKey = key;
        lastGroup = group;
        return group;
    }

    private boolean putDiscovered(ResourceLocation structure, long startChunk) {
        var chunks = discoveredStructures.get(structure);
        if (chunks == null) {
            chunks = new LongOpenHashSet();
            discoveredStructures.put(structure, chunks);
        }
        return chunks.add(startChunk);
    }

    private void extendTo(TileGroup group) {
        for (int ly = 0; ly < TileGroup.CHUNK_STEP; ly++) {
            for (int lx = 0; lx < TileGroup.CHUNK_STEP; lx++) {
                if (group.getLocal(lx, ly) != null) scope.extendTo(group.scope.minX + lx, group.scope.minY + ly);
            }
        }
    }
}
