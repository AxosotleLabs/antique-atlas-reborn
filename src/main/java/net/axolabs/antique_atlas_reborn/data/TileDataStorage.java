package net.axolabs.antique_atlas_reborn.data;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.network.s2c.PutGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


/** Глобальные (пользовательские) тайлы измерения. Ключ — ChunkPos.asLong. */
public class TileDataStorage extends AtlasSavedData {
    private static final int VERSION = 1;
    private static final String TAG_VERSION = "laVersion";
    private static final String TAG_TILE_LIST = "tiles";
    private static final int TILES_PER_PACKET = 10000;

    public static final SavedDataKind<TileDataStorage> TYPE = new SavedDataKind<>(TileDataStorage::new, TileDataStorage::load);

    private final Long2ObjectOpenHashMap<ResourceLocation> tiles = new Long2ObjectOpenHashMap<>();


    public TileDataStorage() {
    }

    public static TileDataStorage load(CompoundTag tag, HolderLookup.Provider provider) {
        var data = new TileDataStorage();
        if (NbtUtil.getInt(tag, TAG_VERSION) < VERSION) return data;
        var list = NbtUtil.getList(tag, TAG_TILE_LIST, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var tile = NbtUtil.getCompound(list, i);
            var id = ResourceLocation.tryParse(NbtUtil.getString(tile, "id"));
            if (id != null) data.tiles.put(ChunkPos.asLong(NbtUtil.getInt(tile, "x"), NbtUtil.getInt(tile, "y")), id);
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt(TAG_VERSION, VERSION);
        var list = new ListTag();
        for (var entry : tiles.long2ObjectEntrySet()) {
            long key = entry.getLongKey();
            var tile = new CompoundTag();
            tile.putInt("x", ChunkPos.getX(key));
            tile.putInt("y", ChunkPos.getZ(key));
            tile.putString("id", entry.getValue().toString());
            list.add(tile);
        }
        tag.put(TAG_TILE_LIST, list);
        return tag;
    }

    public @Nullable ResourceLocation getTile(int x, int z) {
        return tiles.isEmpty() ? null : tiles.get(ChunkPos.asLong(x, z));
    }

    public void setTile(int x, int z, ResourceLocation tile) {
        tiles.put(ChunkPos.asLong(x, z), tile);
        setDirty();
    }

    public void removeTile(int x, int z) {
        if (tiles.remove(ChunkPos.asLong(x, z)) != null) setDirty();
    }

    public boolean isEmpty() {
        return tiles.isEmpty();
    }

    public void syncToPlayer(Player player, ResourceKey<Level> world) {
        if (!(player instanceof ServerPlayer sp) || tiles.isEmpty()) return;
        var it = tiles.long2ObjectEntrySet().fastIterator();
        int remaining = tiles.size();
        while (remaining > 0) {
            int size = Math.min(remaining, TILES_PER_PACKET);
            var chunks = new long[size];
            var ids = new ResourceLocation[size];
            for (int i = 0; i < size; i++) {
                var entry = it.next();
                chunks[i] = entry.getLongKey();
                ids[i] = entry.getValue();
            }
            new PutGlobalTileS2CPacket(world, chunks, ids).send(sp);
            remaining -= size;
        }
    }
}
