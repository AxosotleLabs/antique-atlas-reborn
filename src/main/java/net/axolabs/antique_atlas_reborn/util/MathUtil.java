package net.axolabs.antique_atlas_reborn.util;

public final class MathUtil {

    private MathUtil() {
    }

    /**
     * Округление к нулю до кратного base.
     */
    public static int roundToBase(int a, int base) {
        return a - a % base;
    }

    public static long hashCode(int x, int y, int z) {
        long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        l = l * l * 42317861L + l * 11L;
        return l >> 16;
    }
}
