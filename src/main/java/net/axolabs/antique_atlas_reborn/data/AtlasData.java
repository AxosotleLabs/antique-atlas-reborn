package net.axolabs.antique_atlas_reborn.data;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.s2c.MapDataS2CPacket;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.*;

public class AtlasData extends AtlasSavedData {
    public static final int VERSION = 2;
    public static final String TAG_VERSION = "laVersion";
    public static final String TAG_WORLD_MAP_LIST = "qWorldMap";
    public static final String TAG_WORLD_ID = "qWorldID";
    public static final String TAG_VISITED_CHUNKS = "qVisitedChunks";
    public static final String TAG_BROWSING_X = "qBrowseX";
    public static final String TAG_BROWSING_Y = "qBrowseY";
    public static final String TAG_BROWSING_ZOOM = "qBrowseZoom";
    public static final String TAG_DISCOVERED_STRUCTURES = "qStructures";

    public static final SavedDataKind<AtlasData> TYPE = new SavedDataKind<>(AtlasData::new, AtlasData::load);

    private final Map<ResourceKey<Level>, WorldData> worldMap = new HashMap<>(4);

    /** Слабые ссылки: вышедший игрок не держится в памяти, а переподключившийся (новый объект) получит синк заново. */
    private final Set<Player> playersSentTo = Collections.newSetFromMap(new WeakHashMap<>());


    public AtlasData() {
    }

    public static AtlasData load(CompoundTag tag, HolderLookup.Provider provider) {
        var data = new AtlasData();
        data.updateFromNbt(tag);
        return data;
    }

    public void updateFromNbt(CompoundTag tag) {
        int version = NbtUtil.getInt(tag, TAG_VERSION);
        if (version != VERSION) {
            AntiqueAtlasReborn.LOGGER.warn("Неподдерживаемая версия данных атласа: {} (текущая {}), данные пропущены", version, VERSION);
            return;
        }

        var list = NbtUtil.getList(tag, TAG_WORLD_MAP_LIST, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var worldTag = NbtUtil.getCompound(list, i);
            var id = ResourceLocation.tryParse(NbtUtil.getString(worldTag, TAG_WORLD_ID));
            if (id == null) continue;

            var worldData = getWorldData(ResourceKey.create(Registries.DIMENSION, id));
            if (NbtUtil.contains(worldTag, TAG_VISITED_CHUNKS, Tag.TAG_LIST)) {
                worldData.readFromNBT(NbtUtil.getList(worldTag, TAG_VISITED_CHUNKS, Tag.TAG_COMPOUND));
            }
            // старые сейвы без поля — просто ни одной открытой структуры
            if (NbtUtil.contains(worldTag, TAG_DISCOVERED_STRUCTURES, Tag.TAG_LIST)) {
                worldData.readStructuresFromNBT(NbtUtil.getList(worldTag, TAG_DISCOVERED_STRUCTURES, Tag.TAG_COMPOUND));
            }
            double zoom = NbtUtil.getDouble(worldTag, TAG_BROWSING_ZOOM);
            worldData.loadBrowsingPosition(NbtUtil.getInt(worldTag, TAG_BROWSING_X), NbtUtil.getInt(worldTag, TAG_BROWSING_Y), zoom == 0 ? 0.5 : zoom);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        return writeToNBT(tag, true);
    }

    public CompoundTag writeToNBT(CompoundTag tag, boolean includeTileData) {
        tag.putInt(TAG_VERSION, VERSION);
        var list = new ListTag();
        for (var entry : worldMap.entrySet()) {
            var worldData = entry.getValue();
            var worldTag = new CompoundTag();
            worldTag.putString(TAG_WORLD_ID, entry.getKey().location().toString());
            if (includeTileData) worldTag.put(TAG_VISITED_CHUNKS, worldData.writeToNBT());
            // открытые структуры малы и нужны клиенту сразу — идут и в MapDataS2CPacket
            var structures = worldData.writeStructuresToNBT();
            if (!structures.isEmpty()) worldTag.put(TAG_DISCOVERED_STRUCTURES, structures);
            worldTag.putInt(TAG_BROWSING_X, worldData.getBrowsingX());
            worldTag.putInt(TAG_BROWSING_Y, worldData.getBrowsingY());
            worldTag.putDouble(TAG_BROWSING_ZOOM, worldData.getBrowsingZoom());
            list.add(worldTag);
        }
        tag.put(TAG_WORLD_MAP_LIST, list);
        return tag;
    }

    public void setTile(ResourceKey<Level> world, int x, int y, ResourceLocation tile) {
        getWorldData(world).setTile(x, y, tile);
    }

    public ResourceLocation removeTile(ResourceKey<Level> world, int x, int y) {
        return getWorldData(world).removeTile(x, y);
    }

    public Set<ResourceKey<Level>> getVisitedWorlds() {
        return worldMap.keySet();
    }

    public WorldData getWorldData(ResourceKey<Level> world) {
        var data = worldMap.get(world);
        if (data == null) {
            data = new WorldData(this, world);
            worldMap.put(world, data);
        }
        return data;
    }

    public boolean isEmpty() {
        return worldMap.isEmpty();
    }

    /** Живые игроки, которым синхронизирован атлас (копия). */
    public Collection<Player> getSyncedPlayers() {
        var players = new ArrayList<Player>(playersSentTo.size());
        for (var player : playersSentTo) {
            if (!(player instanceof ServerPlayer sp) || !sp.hasDisconnected()) players.add(player);
        }
        return players;
    }

    public boolean isSyncedToPlayer(Player player) {
        return playersSentTo.contains(player);
    }

    public void sendToSyncedPlayers(CustomPacketPayload payload) {
        for (var player : playersSentTo) {
            if (player instanceof ServerPlayer sp && !sp.hasDisconnected()) Platform.sendToPlayer(sp, payload);
        }
    }

    public void removeSyncedPlayer(Player player) {
        playersSentTo.remove(player);
    }

    /** Отправляет атлас игроку целиком: сначала навигация, затем тайлы всех измерений. */
    public void syncToPlayer(int atlasId, Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        new MapDataS2CPacket(atlasId, writeToNBT(new CompoundTag(), false)).send(sp);
        for (var worldData : worldMap.values()) worldData.syncToPlayer(atlasId, sp);
        playersSentTo.add(player);
    }
}
