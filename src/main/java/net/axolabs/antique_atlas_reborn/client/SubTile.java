package net.axolabs.antique_atlas_reborn.client;

import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import org.jetbrains.annotations.Nullable;

public class SubTile {
    public @Nullable TileTexture texture;
    // координаты на сетке сабтайлов, (0,0) — левый верхний угол
    public int x, y;
    public Shape shape = Shape.CONVEX;
    public final Part part;
    // прозрачность углов: край к неразведанному и проявление новых тайлов
    public float alphaTopLeft = 1, alphaTopRight = 1, alphaBottomLeft = 1, alphaBottomRight = 1;


    public SubTile(Part part) {
        this.part = part;
    }

    public void setAlpha(float topLeft, float topRight, float bottomLeft, float bottomRight) {
        alphaTopLeft = topLeft;
        alphaTopRight = topRight;
        alphaBottomLeft = bottomLeft;
        alphaBottomRight = bottomRight;
    }

    public boolean isInvisible() {
        return alphaTopLeft <= 0 && alphaTopRight <= 0 && alphaBottomLeft <= 0 && alphaBottomRight <= 0;
    }

    /** Альфы углов байтами: TL, TR, BL, BR — от старшего к младшему. */
    public int packAlpha() {
        return toByte(alphaTopLeft) << 24 | toByte(alphaTopRight) << 16 | toByte(alphaBottomLeft) << 8 | toByte(alphaBottomRight);
    }

    public static int argb(int packedAlpha, int shift) {
        return (packedAlpha >>> shift & 0xFF) << 24 | 0xFFFFFF;
    }

    private static int toByte(float alpha) {
        return Math.round(Math.max(0, Math.min(1, alpha)) * 255);
    }

    /**
     * Смещение в текстуре автотайла по X, в сабтайлах.
     */
    public int getTextureU() {
        return switch (shape) {
            case SINGLE_OBJECT -> part.u;
            case CONCAVE -> 2 + part.u;
            case VERTICAL, CONVEX -> part.u * 3;
            case HORIZONTAL, FULL -> 2 - part.u;
        };
    }

    /**
     * Смещение в текстуре автотайла по Y, в сабтайлах.
     */
    public int getTextureV() {
        return switch (shape) {
            case SINGLE_OBJECT, CONCAVE -> part.v;
            case CONVEX, HORIZONTAL -> 2 + part.v * 3;
            case FULL, VERTICAL -> 4 - part.v;
        };
    }

    public enum Shape {
        CONVEX, CONCAVE, HORIZONTAL, VERTICAL, FULL, SINGLE_OBJECT
    }

    public enum Part {
        TOP_LEFT(0, 0), TOP_RIGHT(1, 0), BOTTOM_LEFT(0, 1), BOTTOM_RIGHT(1, 1);

        final int u, v;


        Part(int u, int v) {
            this.u = u;
            this.v = v;
        }
    }
}
