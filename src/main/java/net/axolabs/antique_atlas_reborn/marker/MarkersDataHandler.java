package net.axolabs.antique_atlas_reborn.marker;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

// на сервере один MarkersData на атлас в DataStorage оверворлда (id меток уникальны во всех измерениях),
// на клиенте — кэш по atlasId, только клиентский поток
public class MarkersDataHandler {
    private static final String MARKERS_DATA_PREFIX = "laMarkers_";

    private final Int2ObjectOpenHashMap<MarkersData> clientCache = new Int2ObjectOpenHashMap<>();


    public @Nullable MarkersData getMarkersData(ItemStack stack, Level world) {
        if (world == null || stack.isEmpty() || !(stack.getItem() instanceof AtlasItem)) return null;
        return getMarkersData(AtlasItem.getAtlasID(stack), world);
    }

    public @Nullable MarkersData getMarkersData(int atlasID, Level world) {
        if (world == null) return null;
        if (world.isClientSide()) return getClientMarkersData(atlasID);
        var server = world.getServer();
        return server == null ? null : getServerMarkersData(atlasID, server);
    }

    public MarkersData getServerMarkersData(int atlasID, MinecraftServer server) {
        var key = MARKERS_DATA_PREFIX + atlasID;
        var data = MarkersData.TYPE.computeIfAbsent(server.overworld().getDataStorage(), key);
        if (!data.legacyChecked) {
            data.legacyChecked = true;
            migrateLegacy(server, key, data);
        }
        return data;
    }

    public MarkersData getClientMarkersData(int atlasID) {
        var data = clientCache.get(atlasID);
        if (data == null) {
            data = new MarkersData();
            clientCache.put(atlasID, data);
        }
        return data;
    }

    public void onClientConnectedToServer(boolean ignoredIsRemote) {
        clientCache.clear();
    }

    // раньше метки лежали в DataStorage того измерения, где их поставили — переносим в оверворлд
    private static void migrateLegacy(MinecraftServer server, String key, MarkersData target) {
        for (var level : server.getAllLevels()) {
            if (level.dimension() == Level.OVERWORLD) continue;
            var legacy = MarkersData.TYPE.get(level.getDataStorage(), key);
            if (legacy == null || legacy.isEmpty()) continue;
            int moved = target.absorb(legacy);
            AntiqueAtlasReborn.LOGGER.info("Перенесено {} меток {} из {}", moved, key, level.dimension().location());
        }
    }
}
