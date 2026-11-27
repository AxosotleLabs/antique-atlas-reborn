package net.axolabs.antique_atlas_reborn.gui;

import org.jetbrains.annotations.Nullable;

public enum MapScale {
    SCALE_16B(4.0, "16b", 0xFFA80000),
    SCALE_8B(2.0, "8b", 0xFFA80000),
    SCALE_1C(1.0, "1c", 0xFF000000),
    SCALE_2C(0.5, "2c", 0xFF0000A8),
    SCALE_4C(0.25, "4c", 0xFF0000A8),
    SCALE_8C(0.125, "8c", 0xFF0000A8),
    SCALE_16C(0.0625, "16c", 0xFF0000A8),
    SCALE_32C(0.03125, "32c", 0xFF0000A8);

    private static final MapScale[] VALUES = values();

    private final double scale;
    private final String label;
    private final int color;

    MapScale(double scale, String label, int color) {
        this.scale = scale;
        this.label = label;
        this.color = color;
    }

    public static @Nullable MapScale fromScale(double mapScale) {
        for (var ms : VALUES) {
            if (Double.compare(mapScale, ms.scale) == 0) return ms;
        }
        return null;
    }

    public String getLabel() { return label; }
    public int getColor() { return color; }
}
