package net.axolabs.antique_atlas_reborn.marker.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.texture.Texture;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.axolabs.antique_atlas_reborn.util.BitMatrix;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;

public final class MarkerTextureLoader {
    private static final int ALPHA_THRESHOLD = 8;
    private static final int FALLBACK_SIZE = 16;


    private MarkerTextureLoader() {
    }

    public static Mips load(ResourceLocation accent, ResourceLocation[] icons) {
        var resources = Minecraft.getInstance().getResourceManager();
        int count = icons.length;
        var sizes = new int[count];
        var pixels = new BitMatrix[count];
        var textures = new ITexture[count];
        var accents = new ITexture[count];

        for (int i = 0; i < count; i++) {
            sizes[i] = -1;
            var icon = icons[i];
            if (icon == null) {
                AntiqueAtlasReborn.LOGGER.warn("Marker texture location is null at index {}!", i);
                continue;
            }

            var resource = resources.getResource(icon);
            if (resource.isPresent()) {
                try (var stream = resource.get().open(); var image = NativeImage.read(stream)) {
                    sizes[i] = Math.min(image.getWidth(), image.getHeight());
                    pixels[i] = buildHoverMask(image);
                } catch (IOException e) {
                    AntiqueAtlasReborn.LOGGER.warn("Error getting texture size data for index {} - {}", i, icon);
                }
            } else {
                AntiqueAtlasReborn.LOGGER.warn("Marker texture not found: {}", icon);
            }

            int size = sizes[i] > 0 ? sizes[i] : FALLBACK_SIZE;
            textures[i] = new Texture(icon, size, size);
            accents[i] = new Texture(accent, size, size);
        }
        return new Mips(sizes, pixels, textures, accents);
    }

    // маска наведения: непрозрачные пиксели + 1 пиксель вокруг
    private static BitMatrix buildHoverMask(NativeImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        var matrix = new BitMatrix(width, height, false);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                //? if >=1.21.2 {
                /*int alpha = (image.getPixel(x, y) >> 24) & 0xff;
                *///?} else {
                int alpha = (image.getPixelRGBA(x, y) >> 24) & 0xff;
                //?}
                if (alpha < ALPHA_THRESHOLD) continue;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        matrix.set(x + dx, y + dy, true);
                    }
                }
            }
        }
        return matrix;
    }

    public record Mips(int[] sizes, BitMatrix[] pixels, ITexture[] textures, ITexture[] accents) {
    }
}
