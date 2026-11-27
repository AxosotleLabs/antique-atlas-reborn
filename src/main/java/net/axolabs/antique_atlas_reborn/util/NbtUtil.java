package net.axolabs.antique_atlas_reborn.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * Чтение NBT, одинаковое на всех версиях: с 1.21.5 геттеры CompoundTag возвращают Optional,
 * а у списков нет проверки типа элементов. Отсутствующее значение — 0 / "" / пустой массив, как раньше.
 */
public final class NbtUtil {

    private NbtUtil() {
    }

    public static int getInt(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getIntOr(key, 0);
        *///?} else {
        return tag.getInt(key);
        //?}
    }

    public static double getDouble(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getDoubleOr(key, 0);
        *///?} else {
        return tag.getDouble(key);
        //?}
    }

    public static boolean getBoolean(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getBooleanOr(key, false);
        *///?} else {
        return tag.getBoolean(key);
        //?}
    }

    public static String getString(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getStringOr(key, "");
        *///?} else {
        return tag.getString(key);
        //?}
    }

    public static CompoundTag getCompound(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getCompoundOrEmpty(key);
        *///?} else {
        return tag.getCompound(key);
        //?}
    }

    public static CompoundTag getCompound(ListTag list, int index) {
        //? if >=1.21.5 {
        /*return list.getCompoundOrEmpty(index);
        *///?} else {
        return list.getCompound(index);
        //?}
    }

    /** Список под ключом; type — id тега элементов (Tag.TAG_*), на 1.21.5+ не проверяется. */
    public static ListTag getList(CompoundTag tag, String key, int type) {
        //? if >=1.21.5 {
        /*return tag.getListOrEmpty(key);
        *///?} else {
        return tag.getList(key, type);
        //?}
    }

    public static String getString(ListTag list, int index) {
        //? if >=1.21.5 {
        /*return list.getStringOr(index, "");
        *///?} else {
        return list.getString(index);
        //?}
    }

    public static int[] getIntArray(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getIntArray(key).orElse(new int[0]);
        *///?} else {
        return tag.getIntArray(key);
        //?}
    }

    public static byte[] getByteArray(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getByteArray(key).orElse(new byte[0]);
        *///?} else {
        return tag.getByteArray(key);
        //?}
    }

    public static long[] getLongArray(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getLongArray(key).orElse(new long[0]);
        *///?} else {
        return tag.getLongArray(key);
        //?}
    }

    /** Есть ли под ключом тег типа type (Tag.TAG_*). */
    public static boolean contains(CompoundTag tag, String key, int type) {
        var value = tag.get(key);
        return value != null && value.getId() == type;
    }
}
