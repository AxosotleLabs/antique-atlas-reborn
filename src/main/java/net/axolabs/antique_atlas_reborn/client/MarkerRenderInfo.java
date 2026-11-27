package net.axolabs.antique_atlas_reborn.client;

import net.axolabs.antique_atlas_reborn.texture.ITexture;

public class MarkerRenderInfo {
    public final ITexture tex;
    public final ITexture accTex;
    public int x, y;
    public int width, height;
    public int color;


    public MarkerRenderInfo(ITexture tex, ITexture accTex, int x, int y, int width, int height, int color) {
        this.tex = tex;
        this.accTex = accTex;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = color;
    }

    public void scale(double factor) {
        x = (int) ((1 - factor) / 2f * width + x);
        y = (int) ((1 - factor) / 2f * height + y);
        width = (int) (factor * width);
        height = (int) (factor * height);
    }
}
