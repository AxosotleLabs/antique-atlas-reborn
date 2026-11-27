package net.axolabs.antique_atlas_reborn.data;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Серверные и клиентские хранилища разделены: в одиночной игре клиент и сервер живут в одном процессе,
 * и общее хранилище писалось бы с двух потоков.
 */
public class GlobalTileDataHandler {
    private static final String DATA_KEY = "aAtlasTiles";

    private final Map<ResourceKey<Level>, TileDataStorage> server = new ConcurrentHashMap<>(4);
    private final Map<ResourceKey<Level>, TileDataStorage> client = new HashMap<>(4);

    public void onWorldLoad(ServerLevel level) {
        server.put(level.dimension(), TileDataStorage.TYPE.computeIfAbsent(level.getDataStorage(), DATA_KEY));
    }

    public void onWorldUnload(ServerLevel level) {
        server.remove(level.dimension());
    }

    public void onServerStopped() {
        server.clear();
    }

    public void onClientConnectedToServer() {
        client.clear();
    }

    /** Клиентский level → клиентская копия, серверный → серверные данные. */
    public TileDataStorage getData(Level level) {
        if (level.isClientSide()) return getClientData(level.dimension());
        if (!server.containsKey(level.dimension()) && level instanceof ServerLevel sl) onWorldLoad(sl);
        return getData(level.dimension());
    }

    /** Серверные данные измерения. */
    public TileDataStorage getData(ResourceKey<Level> world) {
        var data = server.get(world);
        if (data == null) {
            data = new TileDataStorage();
            server.put(world, data);
        }
        return data;
    }

    /** Клиентская копия (обработчики S2C-пакетов). */
    public TileDataStorage getClientData(ResourceKey<Level> world) {
        var data = client.get(world);
        if (data == null) {
            data = new TileDataStorage();
            client.put(world, data);
        }
        return data;
    }

    public void onPlayerLogin(ServerPlayer player) {
        server.forEach((world, data) -> data.syncToPlayer(player, world));
    }
}
