package net.axolabs.antique_atlas_reborn.client.texture;

import net.minecraft.resources.ResourceLocation;

public class IconTexture extends ATexture {
    public static final int SIZE = 16;


    public IconTexture(ResourceLocation texture) {
        super(texture);
    }

    @Override
    public int width() { return SIZE; }

    @Override
    public int height() { return SIZE; }
}
