package net.axolabs.antique_atlas_reborn.data;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Квадрат 16x16 чанков. Хранится и передаётся палитрой: индекс 0 — пусто, 1..N — id из палитры. */
public class TileGroup implements ITileStorage {
    public static final int CHUNK_STEP = 16;
    public static final int SIZE = CHUNK_STEP * CHUNK_STEP;

    private static final String TAG_POSITION = "p";
    private static final String TAG_PALETTE = "pl";
    private static final String TAG_INDICES = "i";

    public static final StreamCodec<FriendlyByteBuf, TileGroup> STREAM_CODEC = StreamCodec.of(TileGroup::write, TileGroup::read);

    final Rect scope = new Rect(0, 0, CHUNK_STEP - 1, CHUNK_STEP - 1);
    final ResourceLocation[] tiles = new ResourceLocation[SIZE];


    public TileGroup(int minX, int minY) {
        scope.set(minX, minY, minX + CHUNK_STEP - 1, minY + CHUNK_STEP - 1);
    }

    public static TileGroup fromNBT(CompoundTag tag) {
        var pos = NbtUtil.getIntArray(tag, TAG_POSITION);
        var group = pos.length >= 2 ? new TileGroup(pos[0], pos[1]) : new TileGroup(0, 0);
        var list = NbtUtil.getList(tag, TAG_PALETTE, Tag.TAG_STRING);
        var palette = new ResourceLocation[list.size() + 1];
        for (int i = 0; i < list.size(); i++) palette[i + 1] = ResourceLocation.tryParse(NbtUtil.getString(list, i));

        if (NbtUtil.contains(tag, TAG_INDICES, Tag.TAG_BYTE_ARRAY)) {
            var idx = NbtUtil.getByteArray(tag, TAG_INDICES);
            for (int i = 0; i < SIZE && i < idx.length; i++) group.tiles[i] = paletteAt(palette, idx[i] & 0xFF);
        } else {
            var idx = NbtUtil.getIntArray(tag, TAG_INDICES);
            for (int i = 0; i < SIZE && i < idx.length; i++) group.tiles[i] = paletteAt(palette, idx[i]);
        }
        return group;
    }

    public CompoundTag writeToNBT(CompoundTag tag) {
        var palette = new ArrayList<ResourceLocation>();
        var indices = buildIndices(palette);
        var list = new ListTag();
        for (var id : palette) list.add(StringTag.valueOf(id.toString()));

        tag.putIntArray(TAG_POSITION, new int[]{scope.minX, scope.minY});
        tag.put(TAG_PALETTE, list);
        if (palette.size() < 256) {
            var bytes = new byte[SIZE];
            for (int i = 0; i < SIZE; i++) bytes[i] = (byte) indices[i];
            tag.putByteArray(TAG_INDICES, bytes);
        } else {
            tag.putIntArray(TAG_INDICES, indices);
        }
        return tag;
    }

    public TileGroup copy() {
        var copy = new TileGroup(scope.minX, scope.minY);
        System.arraycopy(tiles, 0, copy.tiles, 0, SIZE);
        return copy;
    }

    public boolean isEmpty() {
        for (var tile : tiles) {
            if (tile != null) return false;
        }
        return true;
    }

    @Override
    public void setTile(int x, int y, ResourceLocation tile) {
        if (!contains(x, y)) return;
        tiles[(x - scope.minX) + (y - scope.minY) * CHUNK_STEP] = tile;
    }

    @Override
    public ResourceLocation removeTile(int x, int y) {
        if (!contains(x, y)) return null;
        int i = (x - scope.minX) + (y - scope.minY) * CHUNK_STEP;
        var old = tiles[i];
        tiles[i] = null;
        return old;
    }

    @Override
    public ResourceLocation getTile(int x, int y) {
        if (!contains(x, y)) return null;
        return tiles[(x - scope.minX) + (y - scope.minY) * CHUNK_STEP];
    }

    /** Без проверки границ: lx, ly в 0..15. */
    public ResourceLocation getLocal(int lx, int ly) {
        return tiles[lx + ly * CHUNK_STEP];
    }

    public void setLocal(int lx, int ly, ResourceLocation tile) {
        tiles[lx + ly * CHUNK_STEP] = tile;
    }

    @Override
    public boolean hasTileAt(int x, int y) {
        return getTile(x, y) != null;
    }

    @Override
    public Rect getScope() {
        return scope;
    }

    private boolean contains(int x, int y) {
        return x >= scope.minX && y >= scope.minY && x <= scope.maxX && y <= scope.maxY;
    }

    private int[] buildIndices(List<ResourceLocation> palette) {
        var lookup = new Object2IntOpenHashMap<ResourceLocation>();
        var indices = new int[SIZE];
        for (int i = 0; i < SIZE; i++) {
            var tile = tiles[i];
            if (tile == null) continue;
            int idx = lookup.getInt(tile);
            if (idx == 0) {
                palette.add(tile);
                idx = palette.size();
                lookup.put(tile, idx);
            }
            indices[i] = idx;
        }
        return indices;
    }

    private static ResourceLocation paletteAt(ResourceLocation[] palette, int idx) {
        return idx > 0 && idx < palette.length ? palette[idx] : null;
    }

    private static void write(FriendlyByteBuf buf, TileGroup group) {
        var palette = new ArrayList<ResourceLocation>();
        var indices = group.buildIndices(palette);
        buf.writeVarInt(group.scope.minX);
        buf.writeVarInt(group.scope.minY);
        buf.writeVarInt(palette.size());
        for (var id : palette) buf.writeResourceLocation(id);
        if (palette.size() < 256) {
            for (int idx : indices) buf.writeByte(idx);
        } else {
            for (int idx : indices) buf.writeShort(idx);
        }
    }

    private static TileGroup read(FriendlyByteBuf buf) {
        var group = new TileGroup(buf.readVarInt(), buf.readVarInt());
        int size = buf.readVarInt();
        var palette = new ResourceLocation[size + 1];
        for (int i = 1; i <= size; i++) palette[i] = buf.readResourceLocation();
        boolean wide = size >= 256;
        for (int i = 0; i < SIZE; i++) {
            group.tiles[i] = paletteAt(palette, wide ? buf.readUnsignedShort() : buf.readUnsignedByte());
        }
        return group;
    }
}
