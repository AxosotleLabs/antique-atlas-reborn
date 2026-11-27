package net.axolabs.antique_atlas_reborn.api.client.impl;

import net.axolabs.antique_atlas_reborn.api.MarkerAPI;
import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.axolabs.antique_atlas_reborn.network.c2s.DeleteMarkerC2SPacket;
import net.axolabs.antique_atlas_reborn.network.c2s.PutMarkerC2SPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MarkerApiImplClient implements MarkerAPI {

    @Override
    public @Nullable Marker putMarker(@NotNull Level world, boolean visibleAhead, int atlasID, ResourceLocation marker,
                                      Component label, int x, int z, int color) {
        new PutMarkerC2SPacket(atlasID, marker, x, z, visibleAhead, label, color).send();
        return null;
    }

    @Override
    public @Nullable Marker putGlobalMarker(@NotNull Level world, boolean visibleAhead, ResourceLocation marker,
                                            Component label, int x, int z, int color) {
        return null;
    }

    @Override
    public void deleteMarker(@NotNull Level world, int atlasID, int markerID) {
        new DeleteMarkerC2SPacket(atlasID, markerID).send();
    }

    @Override
    public void deleteGlobalMarker(@NotNull Level world, int markerID) {
    }
}
