package net.axolabs.antique_atlas_reborn.util;

public class Rect {
    public int minX, minY, maxX, maxY;


    public Rect() {
        this(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
    }

    public Rect(int minX, int minY, int maxX, int maxY) {
        set(minX, minY, maxX, maxY);
    }

    public Rect(Rect r) {
        this(r.minX, r.minY, r.maxX, r.maxY);
    }

    public Rect set(int minX, int minY, int maxX, int maxY) {
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        return this;
    }

    public Rect set(Rect r) {
        return set(r.minX, r.minY, r.maxX, r.maxY);
    }

    public int getWidth() { return maxX - minX; }
    public int getHeight() { return maxY - minY; }

    public void extendTo(int x, int y) {
        if (x < minX) minX = x;
        if (x > maxX) maxX = x;
        if (y < minY) minY = y;
        if (y > maxY) maxY = y;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Rect r && minX == r.minX && minY == r.minY && maxX == r.maxX && maxY == r.maxY;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * (31 * minX + minY) + maxX) + maxY;
    }

    @Override
    public String toString() {
        return "Rect{" + minX + ", " + minY + ", " + maxX + ", " + maxY + "}";
    }
}
