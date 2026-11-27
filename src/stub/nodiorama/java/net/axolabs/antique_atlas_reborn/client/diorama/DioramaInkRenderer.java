package net.axolabs.antique_atlas_reborn.client.diorama;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Заглушка акварели Diorama для узлов без компата: API как у client/diorama/DioramaInkRenderer,
 * диорама никогда не готова — атлас и миникарта рисуют плоские тайлы.
 * Заглушки не проходят через Stonecutter, поэтому GUI-контекст тут просто Object (GuiGraphics / GuiGraphicsExtractor).
 */
public final class DioramaInkRenderer {
    private final int width, height;


    public DioramaInkRenderer() {
        this(0, 0);
    }

    public DioramaInkRenderer(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public DioramaInkRenderer area(int left, int top, int right, int bottom, int centerX, int centerY) {
        return this;
    }

    public DioramaInkRenderer fade(float left, float top, float right, float bottom, float width) {
        return this;
    }

    public DioramaInkRenderer circle(float x, float y, float radius, float fade) {
        return this;
    }

    public DioramaInkRenderer view(double worldX, double worldZ, double scale, double groundY) {
        return this;
    }

    public DioramaInkRenderer layer(int layer) {
        return this;
    }

    public int guiWidth() {
        return width;
    }

    public int guiHeight() {
        return height;
    }

    public static int pixelsPerGuiPixel() {
        return 1;
    }

    public boolean prepare(@Nullable Object graphics, ResourceKey<Level> dimension, ResourceKey<Level> atlasLayer, WorldData data) {
        return false;
    }

    public boolean hasImage() {
        return false;
    }

    public void blit(Object graphics, float amount) {
    }

    public void drawPage(PoseStack pose, QuadBuffers buffer, float x0, float y0, float x1, float y1, float amount) {
    }

    public void close() {
    }
}
