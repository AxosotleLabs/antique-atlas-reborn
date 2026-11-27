package net.axolabs.antique_atlas_reborn.api.impl;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.MarkerAPI;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.marker.GlobalMarkersData;
import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.axolabs.antique_atlas_reborn.marker.MarkerType;
import net.axolabs.antique_atlas_reborn.marker.MarkersData;
import net.axolabs.antique_atlas_reborn.network.c2s.DeleteMarkerC2SPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DeleteMarkerS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutMarkersS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.S2CPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MarkerApiImpl implements MarkerAPI {

    @Override
    public @Nullable Marker putMarker(@NotNull Level world, boolean visibleAhead, int atlasID, ResourceLocation marker,
                                      Component label, int x, int z, int color) {
        return doPutMarker(world, visibleAhead, atlasID, marker, label, x, z, color);
    }

    @Override
    public @Nullable Marker putGlobalMarker(@NotNull Level world, boolean visibleAhead, ResourceLocation marker,
                                            Component label, int x, int z, int color) {
        return doPutMarker(world, visibleAhead, GlobalMarkersData.ATLAS_ID, marker, label, x, z, color);
    }

    @Override
    public void deleteMarker(@NotNull Level world, int atlasID, int markerID) {
        doDeleteMarker(world, atlasID, markerID);
    }

    @Override
    public void deleteGlobalMarker(@NotNull Level world, int markerID) {
        doDeleteMarker(world, GlobalMarkersData.ATLAS_ID, markerID);
    }

    private static @Nullable Marker doPutMarker(Level world, boolean visibleAhead, int atlasID, ResourceLocation type,
                                                Component label, int x, int z, int color) {
        if (world.isClientSide()) return null;
        var data = getServerData(world, atlasID);
        if (data == null) return null;

        var marker = data.createAndSaveMarker(MarkerType.byId(type), world.dimension(), x, z, visibleAhead, label, color);
        if (marker == null) return null;

        broadcast(data, atlasID, new PutMarkersS2CPacket(atlasID, world.dimension(), List.of(marker)));
        return marker;
    }

    private static void doDeleteMarker(Level world, int atlasID, int markerID) {
        if (world.isClientSide()) {
            if (atlasID == GlobalMarkersData.ATLAS_ID) {
                AntiqueAtlasReborn.LOGGER.warn("Client tried to delete a global marker!");
                return;
            }
            new DeleteMarkerC2SPacket(atlasID, markerID).send();
            return;
        }

        var data = getServerData(world, atlasID);
        if (data == null || data.removeMarker(markerID) == null) return;
        broadcast(data, atlasID, new DeleteMarkerS2CPacket(atlasID, markerID));
    }

    private static @Nullable MarkersData getServerData(Level world, int atlasID) {
        var server = world.getServer();
        if (server == null) return null;
        return atlasID == GlobalMarkersData.ATLAS_ID
                ? AtlasStorage.GLOBAL_MARKERS.getServerData(server)
                : AtlasStorage.MARKERS.getServerMarkersData(atlasID, server);
    }

    // глобальные метки есть у всех игроков, локальные — только у тех, кому синкнут этот атлас
    private static void broadcast(MarkersData data, int atlasID, S2CPacket packet) {
        if (atlasID == GlobalMarkersData.ATLAS_ID) {
            packet.sendToAll();
        } else {
            packet.send(data.getSyncedPlayers());
        }
    }
}
