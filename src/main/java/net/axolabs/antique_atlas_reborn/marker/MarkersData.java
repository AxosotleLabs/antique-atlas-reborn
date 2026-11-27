package net.axolabs.antique_atlas_reborn.marker;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.data.AtlasSavedData;
import net.axolabs.antique_atlas_reborn.data.SavedDataKind;
import net.axolabs.antique_atlas_reborn.network.s2c.PutMarkersS2CPacket;
import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class MarkersData extends AtlasSavedData {
    private static final int VERSION = 1;
    private static final String TAG_VERSION = "laVersion";
    private static final String TAG_WORLD_MAP_LIST = "worldMap";
    private static final String TAG_WORLD_ID = "worldID";
    private static final String TAG_MARKERS = "markers";
    private static final String TAG_MARKER_ID = "id";
    private static final String TAG_MARKER_TYPE = "markerType";
    private static final String TAG_MARKER_LABEL = "label";
    private static final String TAG_MARKER_X = "x";
    private static final String TAG_MARKER_Y = "y";
    private static final String TAG_MARKER_VISIBLE_AHEAD = "visAh";
    private static final String TAG_MARKER_COLOR = "color";

    public static final SavedDataKind<MarkersData> TYPE = new SavedDataKind<>(MarkersData::new, MarkersData::load);

    /** Сторона бакета меток в чанках. */
    public static final int CHUNK_STEP = 8;

    private final Set<Player> playersSentTo = Collections.newSetFromMap(new WeakHashMap<>());
    private final Int2ObjectOpenHashMap<Marker> idMap = new Int2ObjectOpenHashMap<>();
    private final Map<ResourceKey<Level>, DimensionMarkersData> worldMap = new HashMap<>(4);
    private int largestID = 0;
    boolean legacyChecked = false;


    public MarkersData() {
    }

    public static MarkersData load(CompoundTag compound, HolderLookup.Provider provider) {
        var data = new MarkersData();
        doReadNbt(compound, data, provider);
        return data;
    }

    protected static void doReadNbt(CompoundTag compound, MarkersData data, HolderLookup.Provider provider) {
        int version = NbtUtil.getInt(compound, TAG_VERSION);
        if (version < VERSION) {
            AntiqueAtlasReborn.LOGGER.warn("Формат данных меток устарел! Было {}, текущий {}", version, VERSION);
            return;
        }

        boolean changed = false;
        var dimensionList = NbtUtil.getList(compound, TAG_WORLD_MAP_LIST, Tag.TAG_COMPOUND);
        for (int d = 0; d < dimensionList.size(); d++) {
            var tag = NbtUtil.getCompound(dimensionList, d);
            var worldId = ResourceLocation.tryParse(NbtUtil.getString(tag, TAG_WORLD_ID));
            if (worldId == null) continue;
            var world = ResourceKey.create(Registries.DIMENSION, worldId);

            var markers = NbtUtil.getList(tag, TAG_MARKERS, Tag.TAG_COMPOUND);
            for (int i = 0; i < markers.size(); i++) {
                var markerTag = NbtUtil.getCompound(markers, i);

                int id = NbtUtil.getInt(markerTag, TAG_MARKER_ID);
                if (data.idMap.containsKey(id)) {
                    AntiqueAtlasReborn.LOGGER.warn("Загрузка метки с дублирующимся идентификатором {}. Будет присвоен новый ID", id);
                    id = data.getNewID();
                    changed = true;
                }
                if (data.largestID < id) data.largestID = id;

                var typeId = ResourceLocation.tryParse(NbtUtil.getString(markerTag, TAG_MARKER_TYPE));
                var type = MarkerType.byId(typeId);
                if (!type.getId().equals(typeId)) changed = true;

                var label = labelFromJson(NbtUtil.getString(markerTag, TAG_MARKER_LABEL), provider);
                var marker = new Marker(
                        id,
                        type,
                        label != null ? label : Component.empty(),
                        world,
                        NbtUtil.getInt(markerTag, TAG_MARKER_X),
                        NbtUtil.getInt(markerTag, TAG_MARKER_Y),
                        NbtUtil.getBoolean(markerTag, TAG_MARKER_VISIBLE_AHEAD),
                        NbtUtil.getInt(markerTag, TAG_MARKER_COLOR)
                );
                data.loadMarker(marker);
            }
        }
        // старый формат типа (путь текстуры) или переназначенные id — пересохраним
        if (changed) data.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag compound, HolderLookup.Provider provider) {
        compound.putInt(TAG_VERSION, VERSION);
        var dimensionList = new ListTag();
        for (var entry : worldMap.entrySet()) {
            var markers = new ListTag();
            for (var marker : entry.getValue().getAllMarkers()) {
                var markerTag = new CompoundTag();
                markerTag.putInt(TAG_MARKER_ID, marker.getId());
                markerTag.putString(TAG_MARKER_TYPE, marker.getType().toString());
                markerTag.putString(TAG_MARKER_LABEL, labelToJson(marker.getLabel(), provider));
                markerTag.putInt(TAG_MARKER_X, marker.getX());
                markerTag.putInt(TAG_MARKER_Y, marker.getZ());
                markerTag.putBoolean(TAG_MARKER_VISIBLE_AHEAD, marker.isVisibleAhead());
                markerTag.putInt(TAG_MARKER_COLOR, marker.getColor());
                markers.add(markerTag);
            }
            if (markers.isEmpty()) continue;

            var tag = new CompoundTag();
            tag.putString(TAG_WORLD_ID, entry.getKey().location().toString());
            tag.put(TAG_MARKERS, markers);
            dimensionList.add(tag);
        }
        compound.put(TAG_WORLD_MAP_LIST, dimensionList);
        return compound;
    }

    public Set<ResourceKey<Level>> getVisitedDimensions() {
        return worldMap.keySet();
    }

    public DimensionMarkersData getMarkersDataInWorld(ResourceKey<Level> world) {
        var data = worldMap.get(world);
        if (data == null) {
            data = new DimensionMarkersData(this, world);
            worldMap.put(world, data);
        }
        return data;
    }

    /** Координаты — бакеты (чанк / {@link #CHUNK_STEP}). Может вернуть null. */
    public @Nullable List<Marker> getMarkersAtChunk(ResourceKey<Level> world, int bucketX, int bucketZ) {
        var data = worldMap.get(world);
        return data == null ? null : data.getMarkersAtChunk(bucketX, bucketZ);
    }

    public @Nullable Marker getMarkerByID(int id) {
        return idMap.get(id);
    }

    public @Nullable Marker removeMarker(int id) {
        var marker = idMap.remove(id);
        if (marker == null) return null;
        var data = worldMap.get(marker.getWorld());
        if (data != null) data.removeMarker(marker);
        setDirty();
        return marker;
    }

    public boolean isFull() {
        return idMap.size() >= AtlasConfig.MARKER_LIMIT.get();
    }

    /** Только сервер. Возвращает null, если достигнут лимит меток. */
    public @Nullable Marker createAndSaveMarker(MarkerType type, ResourceKey<Level> world, int x, int z,
                                                boolean visibleAhead, Component label, int color) {
        if (isFull()) {
            AntiqueAtlasReborn.LOGGER.warn("Не удалось добавить метку: достигнут предел в {} меток", AtlasConfig.MARKER_LIMIT.get());
            return null;
        }
        var marker = new Marker(getNewID(), type, label, world, x, z, visibleAhead, color);
        idMap.put(marker.getId(), marker);
        getMarkersDataInWorld(world).insert(marker);
        setDirty();
        return marker;
    }

    public @Nullable Marker createAndSaveMarker(ResourceLocation type, ResourceKey<Level> world, int x, int z,
                                                boolean visibleAhead, Component label, int color) {
        return createAndSaveMarker(MarkerType.byId(type), world, x, z, visibleAhead, label, color);
    }

    /** Загрузка из NBT / от сервера. Метка с уже занятым id или сверх лимита не добавляется. */
    public Marker loadMarker(Marker marker) {
        if (idMap.containsKey(marker.getId())) return marker;
        if (isFull()) {
            AntiqueAtlasReborn.LOGGER.warn("Не удалось добавить метку. Атлас достиг предела в {} меток", AtlasConfig.MARKER_LIMIT.get());
            return marker;
        }
        idMap.put(marker.getId(), marker);
        getMarkersDataInWorld(marker.getWorld()).insert(marker);
        return marker;
    }

    /** Переносит все метки из other (с новыми id) и очищает other. */
    int absorb(MarkersData other) {
        int moved = 0;
        for (var marker : other.idMap.values()) {
            if (createAndSaveMarker(marker.getMarkerType(), marker.getWorld(), marker.getX(), marker.getZ(),
                    marker.isVisibleAhead(), marker.getLabel(), marker.getColor()) != null) moved++;
        }
        other.idMap.clear();
        other.worldMap.clear();
        other.setDirty();
        return moved;
    }

    public boolean isSyncedOnPlayer(Player player) {
        return playersSentTo.contains(player);
    }

    /** Живые игроки, которым уже отправлены эти данные. */
    public List<ServerPlayer> getSyncedPlayers() {
        var list = new ArrayList<ServerPlayer>(playersSentTo.size());
        for (var player : playersSentTo) {
            if (player instanceof ServerPlayer sp && !sp.hasDisconnected()) list.add(sp);
        }
        return list;
    }

    public void syncToPlayer(int atlasID, ServerPlayer player) {
        for (var entry : worldMap.entrySet()) {
            var markers = entry.getValue().getAllMarkers();
            if (markers.isEmpty()) continue;
            new PutMarkersS2CPacket(atlasID, entry.getKey(), new ArrayList<>(markers)).send(player);
        }
        playersSentTo.add(player);
    }

    public boolean isEmpty() {
        return idMap.isEmpty();
    }

    private int getNewID() {
        return ++largestID;
    }

    // подпись метки хранится JSON-строкой, как раньше Component.Serializer (его нет с 1.21.6)
    private static @Nullable Component labelFromJson(String json, HolderLookup.Provider provider) {
        try {
            //? if >=1.20.5 {
            return ComponentSerialization.CODEC.parse(provider.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(json))
                    .result().orElse(null);
            //?} else {
            /*return Component.Serializer.fromJson(json);
            *///?}
        } catch (JsonParseException e) {
            return null;
        }
    }

    private static String labelToJson(Component label, HolderLookup.Provider provider) {
        //? if >=1.20.5 {
        return ComponentSerialization.CODEC.encodeStart(provider.createSerializationContext(JsonOps.INSTANCE), label)
                .result().map(JsonElement::toString).orElse("");
        //?} else {
        /*return Component.Serializer.toJson(label);
        *///?}
    }
}
