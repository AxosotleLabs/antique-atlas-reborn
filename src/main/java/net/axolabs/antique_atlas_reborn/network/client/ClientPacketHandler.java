package net.axolabs.antique_atlas_reborn.network.client;

import net.axolabs.antique_atlas_reborn.client.TileReveal;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.gui.GuiAtlas;
import net.axolabs.antique_atlas_reborn.marker.GlobalMarkersData;
import net.axolabs.antique_atlas_reborn.marker.MarkersData;
import net.axolabs.antique_atlas_reborn.network.s2c.CaveDimensionsS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DeleteGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DeleteMarkerS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DimensionUpdateS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DiscoveredStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.MapDataS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutMarkersS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.TileGroupsS2CPacket;
import net.axolabs.antique_atlas_reborn.structure.client.StructureClientStorage;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ChunkPos;

// клиентская обработка S2C-пакетов; вызывается только из enqueueWork на клиенте
public final class ClientPacketHandler {

    private ClientPacketHandler() {
    }

    public static void handleMapData(MapDataS2CPacket packet) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        AtlasStorage.TILES.getData(packet.atlasId(), mc.level).updateFromNbt(packet.data());
        if (AtlasConfig.DO_SAVE_BROWSING_POS.get() && mc.screen instanceof GuiAtlas gui) gui.loadSavedBrowsingPosition();
    }

    public static void handleDimensionUpdate(DimensionUpdateS2CPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var worldData = AtlasStorage.TILES.getData(packet.atlasId(), level).getWorldData(packet.world());
        for (var tile : packet.tiles()) {
            if (!worldData.hasTileAt(tile.x(), tile.z())) TileReveal.onRevealed(packet.world(), tile.x(), tile.z());
            worldData.setTile(tile.x(), tile.z(), tile.id());
        }
    }

    public static void handleTileGroups(TileGroupsS2CPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var worldData = AtlasStorage.TILES.getData(packet.atlasId(), level).getWorldData(packet.world());
        for (var group : packet.tiles()) {
            worldData.putTileGroup(group);
        }
    }

    public static void handlePutTile(PutTileS2CPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var data = AtlasStorage.TILES.getData(packet.atlasId(), level);
        if (!data.getWorldData(packet.world()).hasTileAt(packet.x(), packet.z())) TileReveal.onRevealed(packet.world(), packet.x(), packet.z());
        data.setTile(packet.world(), packet.x(), packet.z(), packet.tile());
    }

    public static void handlePutGlobalTile(PutGlobalTileS2CPacket packet) {
        var data = AtlasStorage.GLOBAL_TILES.getClientData(packet.world());
        var chunks = packet.chunks();
        var tiles = packet.tiles();
        for (int i = 0; i < chunks.length; i++) {
            data.setTile(ChunkPos.getX(chunks[i]), ChunkPos.getZ(chunks[i]), tiles[i]);
        }
    }

    public static void handleDeleteGlobalTile(DeleteGlobalTileS2CPacket packet) {
        AtlasStorage.GLOBAL_TILES.getClientData(packet.world()).removeTile(packet.chunkX(), packet.chunkZ());
    }

    public static void handlePutMarkers(PutMarkersS2CPacket packet) {
        var data = getMarkersData(packet.atlasId());
        for (var marker : packet.markers()) {
            data.loadMarker(marker);
        }
        refreshBookmarks();
    }

    public static void handleDeleteMarker(DeleteMarkerS2CPacket packet) {
        if (getMarkersData(packet.atlasId()).removeMarker(packet.markerId()) == null) return;
        refreshBookmarks();
    }

    public static void handlePutStructures(PutStructuresS2CPacket packet) {
        StructureClientStorage.add(packet.world(), packet.structures());
    }

    public static void handleDiscoveredStructures(DiscoveredStructuresS2CPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var worldData = AtlasStorage.TILES.getData(packet.atlasId(), level).getWorldData(packet.world());
        for (var key : packet.structures()) {
            worldData.discoverStructure(key.structure(), key.chunk());
        }
    }

    public static void handleCaveDimensions(CaveDimensionsS2CPacket packet) {
        CaveLayers.setClientDimensions(packet.dimensions());
    }

    private static MarkersData getMarkersData(int atlasId) {
        return atlasId == GlobalMarkersData.ATLAS_ID
                ? AtlasStorage.GLOBAL_MARKERS.getClientData()
                : AtlasStorage.MARKERS.getClientMarkersData(atlasId);
    }

    private static void refreshBookmarks() {
        if (Minecraft.getInstance().screen instanceof GuiAtlas gui) gui.updateBookmarkerList();
    }
}
