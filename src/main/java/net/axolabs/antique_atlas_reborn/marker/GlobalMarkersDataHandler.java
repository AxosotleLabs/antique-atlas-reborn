package net.axolabs.antique_atlas_reborn.marker;

import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

// серверные данные лежат в DataStorage оверворлда, у клиента своя копия (даже на интегрированном сервере)
public class GlobalMarkersDataHandler {
    private static final String DATA_KEY = "atlas_global_markers";

    private GlobalMarkersData clientData = new GlobalMarkersData();


    public void onWorldLoad(ServerLevel world) {
        if (world.dimension() == Level.OVERWORLD) getServerData(world.getServer());
    }

    public void onClientConnectedToServer(boolean isRemote) {
        clientData = new GlobalMarkersData();
    }

    /** Данные стороны текущего потока: клиентская копия на клиентском потоке, иначе серверные. */
    public GlobalMarkersData getData() {
        if (Platform.isClientThread()) return clientData;
        var server = Platform.getServer();
        return server != null ? getServerData(server) : clientData;
    }

    public GlobalMarkersData getData(Level level) {
        if (level.isClientSide()) return clientData;
        return getServerData(level.getServer());
    }

    public GlobalMarkersData getClientData() {
        return clientData;
    }

    public GlobalMarkersData getServerData(MinecraftServer server) {
        return GlobalMarkersData.TYPE.computeIfAbsent(server.overworld().getDataStorage(), DATA_KEY);
    }

    public void onPlayerLogin(ServerPlayer player) {
        var data = getServerData(((ServerLevel) player.level()).getServer());
        if (!data.isEmpty()) data.syncOnPlayer(player);
    }
}
