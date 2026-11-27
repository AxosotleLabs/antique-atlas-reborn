package net.axolabs.antique_atlas_reborn.data;

import net.minecraft.world.level.saveddata.SavedData;

/**
 * SavedData мода в NBT. 1.20.5…1.21.4: save(CompoundTag, Provider) — метод самого SavedData;
 * с 1.21.5 SavedData сохраняется кодеком ({@link SavedDataKind} строит его из этих load/save);
 * в 1.20.1 у SavedData save(CompoundTag) без реестров — они берутся у сервера.
 */
public abstract class AtlasSavedData extends SavedData {
    //? if >=1.21.5 || <1.20.5 {
    /*public abstract net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider);
    *///?}

    //? if <1.20.5 {
    /*@Override
    public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag) {
        var server = net.axolabs.antique_atlas_reborn.platform.Platform.getServer();
        return save(tag, server != null ? server.registryAccess() : net.minecraft.core.RegistryAccess.EMPTY);
    }
    *///?}
}
