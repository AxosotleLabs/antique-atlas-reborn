package net.axolabs.antique_atlas_reborn.texture;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public interface ITexture {

    ResourceLocation getTexture();

    int width();

    int height();

    void draw(GuiGraphics graphics, int x, int y);

    void draw(GuiGraphics graphics, int x, int y, int width, int height);

    void drawCenteredWithRotation(GuiGraphics graphics, int x, int y, int width, int height, float rotation);

    void draw(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int regionWidth, int regionHeight);

    void draw(GuiGraphics graphics, int x, int y, int u, int v, int regionWidth, int regionHeight);

    void drawWithLight(QuadBuffers bufferSource, PoseStack pose, int x, int y, int width, int height, int light);

    void drawWithLight(QuadBuffers bufferSource, PoseStack pose, int x, int y, int width, int height, int u, int v, int regionWidth, int regionHeight, int light);

    /**
     * Рисует в мир с ARGB-тонировкой через цвет вершин (без RenderSystem.setShaderColor).
     */
    void drawWithLight(QuadBuffers bufferSource, PoseStack pose, int x, int y, int width, int height, int light, int argb);
}
