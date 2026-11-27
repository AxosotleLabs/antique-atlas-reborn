package net.axolabs.antique_atlas_reborn.util;

import java.util.BitSet;

public final class BitMatrix {
    private final BitSet set;
    private final int width;
    private final int height;


    public BitMatrix(int width, int height, boolean initialValue) {
        this.width = width;
        this.height = height;
        this.set = new BitSet(width * height);
        if (initialValue) set.set(0, width * height);
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    public void set(int x, int y, boolean value) {
        if (!inBounds(x, y)) return;
        set.set(x + y * width, value);
    }

    public boolean get(int x, int y) {
        return inBounds(x, y) && set.get(x + y * width);
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }
}
