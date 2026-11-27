package net.axolabs.antique_atlas_reborn.client.texture;

import net.minecraft.resources.ResourceLocation;

public class Texture extends ATexture {
    private final int width;
    private final int height;


    public Texture(ResourceLocation texture, int width, int height) {
        super(texture);
        this.width = width;
        this.height = height;
    }

    @Override
    public int width() { return width; }

    @Override
    public int height() { return height; }
}
