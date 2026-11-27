package net.axolabs.antique_atlas_reborn.data.scanning;

public enum TileHeightType {
    VALLEY("valley"),
    LOW("low"),
    MID("mid"),
    HIGH("high"),
    PEAK("peak");

    private final String name;

    TileHeightType(String name) {
        this.name = name;
    }

    public static TileHeightType fromY(int y, int seaLevel) {
        if (y < seaLevel + 10) return VALLEY;
        if (y < seaLevel + 20) return LOW;
        if (y < seaLevel + 35) return MID;
        if (y < seaLevel + 50) return HIGH;
        return PEAK;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
