package net.axolabs.antique_atlas_reborn.data;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Данные атласов. На сервере — SavedData в хранилище OVERWORLD (одно на атлас для всех измерений),
 * на клиенте — кэш по id, который живёт до следующего подключения.
 */
public class TileDataHandler {
    private static final String ATLAS_DATA_PREFIX = "atlas_";

    private final Int2ObjectOpenHashMap<AtlasData> client = new Int2ObjectOpenHashMap<>();
    private final Int2ObjectOpenHashMap<AtlasData> server = new Int2ObjectOpenHashMap<>();

    public @Nullable AtlasData getData(ItemStack stack, Level level) {
        if (!(stack.getItem() instanceof AtlasItem)) return null;
        return getData(AtlasItem.getAtlasID(stack), level);
    }

    public AtlasData getData(int atlasId, Level level) {
        if (level.isClientSide()) {
            var data = client.get(atlasId);
            if (data == null) {
                data = new AtlasData();
                client.put(atlasId, data);
            }
            return data;
        }
        return getData(atlasId, Objects.requireNonNull(level.getServer()));
    }

    public AtlasData getData(int atlasId, MinecraftServer mcServer) {
        var data = server.get(atlasId);
        if (data == null) {
            data = AtlasData.TYPE.computeIfAbsent(mcServer.overworld().getDataStorage(), ATLAS_DATA_PREFIX + atlasId);
            server.put(atlasId, data);
        }
        return data;
    }

    public void onServerStopped() {
        server.clear();
    }

    /** Сбрасывает клиентский кэш при входе в мир, чтобы данные не переносились между мирами/серверами. */
    public void onClientConnectedToServer(boolean isRemote) {
        client.clear();
        AtlasStorage.GLOBAL_TILES.onClientConnectedToServer();
    }
}
