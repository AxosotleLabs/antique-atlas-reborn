package net.axolabs.antique_atlas_reborn.texture;

public enum TileElevation {
    VALLEY("valley"),
    LOW("low"),
    MID("mid"),
    HIGH("high"),
    PEAK("peak");

    public static final TileElevation[] VALUES = values();

    private final String name;
    private final String suffix;


    TileElevation(String name) {
        this.name = name;
        this.suffix = "_" + name;
    }

    public String getName() { return name; }
    public String getSuffix() { return suffix; }

    @Override
    public String toString() {
        return name;
    }

    public static TileElevation fromBlocksAboveSea(int elevation) {
        if (elevation < 10) return VALLEY;
        if (elevation < 20) return LOW;
        if (elevation < 35) return MID;
        if (elevation < 50) return HIGH;
        return PEAK;
    }
}
