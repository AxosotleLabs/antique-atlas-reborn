package net.axolabs.antique_atlas_reborn.marker;

import net.axolabs.antique_atlas_reborn.data.SavedDataKind;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class GlobalMarkersData extends MarkersData {
    /** atlasId глобальных меток в пакетах. */
    public static final int ATLAS_ID = -1;

    public static final SavedDataKind<GlobalMarkersData> TYPE = new SavedDataKind<>(GlobalMarkersData::new, GlobalMarkersData::readNbt);


    public GlobalMarkersData() {
    }

    public static GlobalMarkersData readNbt(CompoundTag compound, HolderLookup.Provider lookup) {
        var data = new GlobalMarkersData();
        doReadNbt(compound, data, lookup);
        return data;
    }

    @Override
    public @Nullable Marker createAndSaveMarker(MarkerType type, ResourceKey<Level> world, int x, int z,
                                                boolean visibleAhead, Component label, int color) {
        var marker = super.createAndSaveMarker(type, world, x, z, visibleAhead, label, color);
        return marker == null ? null : marker.setGlobal(true);
    }

    @Override
    public Marker loadMarker(Marker marker) {
        return super.loadMarker(marker).setGlobal(true);
    }

    void syncOnPlayer(ServerPlayer player) {
        syncToPlayer(ATLAS_ID, player);
    }
}
