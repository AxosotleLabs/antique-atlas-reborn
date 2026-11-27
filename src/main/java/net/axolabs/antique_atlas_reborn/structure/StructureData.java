package net.axolabs.antique_atlas_reborn.structure;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.data.AtlasSavedData;
import net.axolabs.antique_atlas_reborn.data.SavedDataKind;
import net.axolabs.antique_atlas_reborn.network.s2c.PutStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Найденные атласами структуры всех измерений. Лежит в DataStorage оверворлда. */
public class StructureData extends AtlasSavedData {
    private static final int VERSION = 1;
    private static final String TAG_VERSION = "version";
    private static final String TAG_DIMENSIONS = "dimensions";
    private static final String TAG_DIMENSION = "dimension";
    private static final String TAG_STRUCTURES = "structures";
    private static final int STRUCTURES_PER_PACKET = 32;
    /** Регион пространственного индекса — 8x8 чанков (128 блоков). */
    public static final int REGION_SHIFT = 7;

    public static final SavedDataKind<StructureData> TYPE = new SavedDataKind<>(StructureData::new, StructureData::load);

    private final Map<ResourceKey<Level>, Map<StructureSummary.Key, StructureSummary>> structures = new HashMap<>();
    /** Регион (ChunkPos.asLong по координатам региона) -> сводки, чей box его задевает. Не сохраняется, строится при add/load. */
    private final Map<ResourceKey<Level>, Long2ObjectOpenHashMap<List<StructureSummary>>> regions = new HashMap<>();


    public StructureData() {
    }

    public static StructureData load(CompoundTag tag, HolderLookup.Provider provider) {
        var data = new StructureData();
        if (NbtUtil.getInt(tag, TAG_VERSION) < VERSION) return data;

        var dimensions = NbtUtil.getList(tag, TAG_DIMENSIONS, Tag.TAG_COMPOUND);
        for (int i = 0; i < dimensions.size(); i++) {
            var dimensionTag = NbtUtil.getCompound(dimensions, i);
            var id = ResourceLocation.tryParse(NbtUtil.getString(dimensionTag, TAG_DIMENSION));
            if (id == null) continue;
            var dimension = ResourceKey.create(Registries.DIMENSION, id);
            var map = data.getStructures(dimension);
            var list = NbtUtil.getList(dimensionTag, TAG_STRUCTURES, Tag.TAG_BYTE_ARRAY);
            for (int j = 0; j < list.size(); j++) {
                try {
                    var buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(((ByteArrayTag) list.get(j)).getAsByteArray()));
                    var summary = StructureSummary.STREAM_CODEC.decode(buf);
                    if (map.putIfAbsent(summary.key(), summary) == null) data.index(dimension, summary);
                } catch (Exception e) {
                    AntiqueAtlasReborn.LOGGER.warn("Битая сводка структуры в {}", id, e);
                }
            }
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt(TAG_VERSION, VERSION);
        var dimensions = new ListTag();
        structures.forEach((dimension, map) -> {
            if (map.isEmpty()) return;
            var list = new ListTag();
            for (var summary : map.values()) {
                var buf = new FriendlyByteBuf(Unpooled.buffer());
                StructureSummary.STREAM_CODEC.encode(buf, summary);
                var bytes = new byte[buf.readableBytes()];
                buf.readBytes(bytes);
                list.add(new ByteArrayTag(bytes));
            }
            var dimensionTag = new CompoundTag();
            dimensionTag.putString(TAG_DIMENSION, dimension.location().toString());
            dimensionTag.put(TAG_STRUCTURES, list);
            dimensions.add(dimensionTag);
        });
        tag.put(TAG_DIMENSIONS, dimensions);
        return tag;
    }

    public boolean has(ResourceKey<Level> dimension, ResourceLocation structure, long chunk) {
        var map = structures.get(dimension);
        return map != null && map.containsKey(new StructureSummary.Key(structure, chunk));
    }

    /** @return false, если структура уже была известна. */
    public boolean add(ResourceKey<Level> dimension, StructureSummary summary) {
        if (getStructures(dimension).putIfAbsent(summary.key(), summary) != null) return false;
        index(dimension, summary);
        setDirty();
        return true;
    }

    public boolean isEmpty() {
        for (var map : structures.values()) {
            if (!map.isEmpty()) return false;
        }
        return true;
    }

    public void syncToPlayer(ServerPlayer player) {
        structures.forEach((dimension, map) -> {
            var batch = new ArrayList<StructureSummary>(STRUCTURES_PER_PACKET);
            for (var summary : map.values()) {
                batch.add(summary);
                if (batch.size() < STRUCTURES_PER_PACKET) continue;
                new PutStructuresS2CPacket(dimension, batch).send(player);
                batch = new ArrayList<>(STRUCTURES_PER_PACKET);
            }
            if (!batch.isEmpty()) new PutStructuresS2CPacket(dimension, batch).send(player);
        });
    }

    /** Сводки, чей box задевает регион (координаты региона — блок >> {@link #REGION_SHIFT}). */
    public @Nullable List<StructureSummary> getRegion(ResourceKey<Level> dimension, int regionX, int regionZ) {
        var map = regions.get(dimension);
        return map == null ? null : map.get(ChunkPos.asLong(regionX, regionZ));
    }

    private void index(ResourceKey<Level> dimension, StructureSummary summary) {
        var map = regions.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
        var box = summary.box();
        int maxX = box.maxX() >> REGION_SHIFT, maxZ = box.maxZ() >> REGION_SHIFT;
        for (int rx = box.minX() >> REGION_SHIFT; rx <= maxX; rx++) {
            for (int rz = box.minZ() >> REGION_SHIFT; rz <= maxZ; rz++) {
                var list = map.get(ChunkPos.asLong(rx, rz));
                if (list == null) {
                    list = new ArrayList<>(2);
                    map.put(ChunkPos.asLong(rx, rz), list);
                }
                list.add(summary);
            }
        }
    }

    private Map<StructureSummary.Key, StructureSummary> getStructures(ResourceKey<Level> dimension) {
        return structures.computeIfAbsent(dimension, d -> new LinkedHashMap<>());
    }
}
