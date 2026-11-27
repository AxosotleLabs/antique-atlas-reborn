package net.axolabs.antique_atlas_reborn.util;

import net.minecraft.resources.ResourceLocation;

public final class IdUtil {

    private IdUtil() {
    }

    /** Разбор id с ошибкой на неверной строке (ResourceLocation.parse; в 1.20.1 — конструктор). */
    public static ResourceLocation parse(String id) {
        //? if >=1.21 {
        return ResourceLocation.parse(id);
        //?} else {
        /*return new ResourceLocation(id);
        *///?}
    }
}
