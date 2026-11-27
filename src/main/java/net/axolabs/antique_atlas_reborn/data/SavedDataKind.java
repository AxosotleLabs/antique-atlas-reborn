package net.axolabs.antique_atlas_reborn.data;

import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Supplier;

//? if >=1.21.5 {
/*import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
*///?} elif >=1.20.2 {
import net.minecraft.world.level.saveddata.SavedData;
//?}
//? if >=26.1 {
/*import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.minecraft.SharedConstants;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.util.Locale;
*///?}

/**
 * Вид SavedData мода: конструктор и чтение из NBT. Ключ файла задаётся при обращении
 * (у атласов он свой у каждого), поэтому тип 1.21.5+ (SavedDataType несёт id) строится на каждый ключ.
 * До 1.20.2 SavedData создаётся парой функций, 1.20.2…1.21.4 — SavedData.Factory.
 */
public final class SavedDataKind<T extends AtlasSavedData> {
    private final Supplier<T> constructor;
    private final BiFunction<CompoundTag, HolderLookup.Provider, T> loader;
    //? if >=1.21.5 {
    /*private final Map<String, SavedDataType<T>> types = new ConcurrentHashMap<>();
    *///?} elif >=1.20.2 {
    private final SavedData.Factory<T> factory;
    //?}


    public SavedDataKind(Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> loader) {
        this.constructor = constructor;
        this.loader = loader;
        //? if >=1.20.2 && <1.21.5 {
        this.factory = new SavedData.Factory<>(constructor, loader, DataFixTypes.LEVEL);
        //?}
    }

    public T computeIfAbsent(DimensionDataStorage storage, String key) {
        //? if >=26.1 {
        /*var migrated = migrateLegacy(storage, key);
        if (migrated != null) return migrated;
        return storage.computeIfAbsent(type(key));
        *///?} elif >=1.21.5 {
        /*return storage.computeIfAbsent(type(key));
        *///?} elif >=1.20.2 {
        return storage.computeIfAbsent(factory, key);
        //?} else {
        /*return storage.computeIfAbsent(tag -> loader.apply(tag, registries()), constructor, key);
        *///?}
    }

    public @Nullable T get(DimensionDataStorage storage, String key) {
        //? if >=1.21.5 {
        /*return storage.get(type(key));
        *///?} elif >=1.20.2 {
        return storage.get(factory, key);
        //?} else {
        /*return storage.get(tag -> loader.apply(tag, registries()), key);
        *///?}
    }

    //? if >=1.21.5 {
    /*private SavedDataType<T> type(String key) {
        //? if >=26.1 {
        /^// с 26.1 у SavedData id: файл data/antique_atlas_reborn/<key>.dat; в id только строчные (у нас есть aAtlasTiles)
        var id = AntiqueAtlasReborn.prefix(key.toLowerCase(Locale.ROOT));
        ^///?} else {
        var id = key;
        //?}
        return types.computeIfAbsent(key, k -> new SavedDataType<>(id, constructor,
                CompoundTag.CODEC.xmap(tag -> loader.apply(tag, registries()), data -> data.save(new CompoundTag(), registries())),
                DataFixTypes.LEVEL));
    }
    *///?}

    //? if >=26.1 {
    /*// Мир из 1.21.x: обновление 26.1 оставляет чужие файлы оверворлда в общем data/<key>.dat, а наш SavedData ищет
    // dimensions/minecraft/overworld/data/antique_atlas_reborn/<key>.dat. Один раз переносим старый файл и
    // переименовываем его в .migrated. (Данные других измерений обновление мира удаляет вместе с DIM-1/DIM1.)
    private @Nullable T migrateLegacy(DimensionDataStorage storage, String key) {
        var server = Platform.getServer();
        if (server == null || storage != server.overworld().getDataStorage()) return null;
        var type = type(key);
        var current = storage.get(type);
        if (current != null) return current;
        var legacy = server.getWorldPath(LevelResource.DATA).resolve(key + ".dat");
        if (!Files.isRegularFile(legacy)) return null;
        try {
            var tag = storage.readTagFromDisk(legacy, DataFixTypes.LEVEL, SharedConstants.getCurrentVersion().dataVersion().version());
            var data = loader.apply(tag.getCompoundOrEmpty("data"), registries());
            storage.set(type, data);
            data.setDirty();
            Files.move(legacy, legacy.resolveSibling(key + ".dat.migrated"));
            AntiqueAtlasReborn.LOGGER.info("Перенесены данные атласа {} из старого формата мира", key);
            return data;
        } catch (Exception e) {
            AntiqueAtlasReborn.LOGGER.error("Не удалось перенести старые данные атласа {}", key, e);
            return null;
        }
    }
    *///?}

    // SavedData читаются и пишутся только при живом сервере
    private static HolderLookup.Provider registries() {
        var server = Platform.getServer();
        return server != null ? server.registryAccess() : RegistryAccess.EMPTY;
    }
}
