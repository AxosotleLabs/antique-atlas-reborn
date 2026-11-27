package net.axolabs.antique_atlas_reborn.util;

/** Каналы ARGB без FastColor/ARGB Minecraft (их имя менялось между версиями). */
public final class ColorUtil {

    private ColorUtil() {
    }

    public static int red(int color) {
        return color >> 16 & 0xFF;
    }

    public static int green(int color) {
        return color >> 8 & 0xFF;
    }

    public static int blue(int color) {
        return color & 0xFF;
    }

    public static float[] getColorFromArgb(int color) {
        return new float[]{red(color) / 255f, green(color) / 255f, blue(color) / 255f};
    }

    /** Цвет красителя ARGB (DyeColor.getTextureDiffuseColor; в 1.20.1 — float[] RGB). */
    public static int dye(net.minecraft.world.item.DyeColor dye) {
        //? if >=1.21 {
        return dye.getTextureDiffuseColor();
        //?} else {
        /*var c = dye.getTextureDiffuseColors();
        return 0xFF000000 | Math.round(c[0] * 255) << 16 | Math.round(c[1] * 255) << 8 | Math.round(c[2] * 255);
        *///?}
    }

    public static int opaque(int color) {
        return color | 0xFF000000;
    }
}
