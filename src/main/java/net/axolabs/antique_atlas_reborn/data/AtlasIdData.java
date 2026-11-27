package net.axolabs.antique_atlas_reborn.data;

import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import java.util.Objects;

/** Счётчик id атласов. Живёт в хранилище OVERWORLD, чтобы id не пересекались между измерениями. */
public class AtlasIdData extends AtlasSavedData {
    private static final String DATA_KEY = "global_atlas_data";
    private static final String TAG_NEXT_ID = "aaNextID";

    public static final SavedDataKind<AtlasIdData> TYPE = new SavedDataKind<>(AtlasIdData::new, AtlasIdData::load);

    private int nextId = 1;


    public static AtlasIdData get(MinecraftServer server) {
        return TYPE.computeIfAbsent(server.overworld().getDataStorage(), DATA_KEY);
    }

    public static AtlasIdData get(Level level) {
        if (level.isClientSide()) throw new IllegalStateException("AtlasIdData доступна только на сервере");
        return get(Objects.requireNonNull(level.getServer()));
    }

    public static int next(Level level) {
        return get(level).getNextAtlasId();
    }

    public int getNextAtlasId() {
        setDirty();
        return nextId++;
    }

    public static AtlasIdData load(CompoundTag tag, HolderLookup.Provider provider) {
        var data = new AtlasIdData();
        data.nextId = Math.max(1, NbtUtil.getInt(tag, TAG_NEXT_ID));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt(TAG_NEXT_ID, nextId);
        return tag;
    }
}
