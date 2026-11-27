package net.axolabs.antique_atlas_reborn.client.texture;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.axolabs.antique_atlas_reborn.client.render.AtlasRenderTypes;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.axolabs.antique_atlas_reborn.client.render.VertexUtil;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public abstract class ATexture implements ITexture {
    public static final int WHITE = 0xFFFFFFFF;

    protected final ResourceLocation texture;
    private final RenderType renderType;


    protected ATexture(ResourceLocation texture) {
        this.texture = texture;
        this.renderType = AtlasRenderTypes.text(texture);
    }

    @Override
    public ResourceLocation getTexture() {
        return texture;
    }

    public RenderType getRenderType() {
        return renderType;
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y) {
        draw(graphics, x, y, width(), height());
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        draw(graphics, x, y, width, height, 0, 0, width(), height());
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y, int u, int v, int regionWidth, int regionHeight) {
        draw(graphics, x, y, regionWidth, regionHeight, u, v, regionWidth, regionHeight);
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int regionWidth, int regionHeight) {
        GuiRender.blit(graphics, texture, x, y, width, height, u, v, regionWidth, regionHeight, width(), height());
    }

    @Override
    public void drawCenteredWithRotation(GuiGraphics graphics, int x, int y, int width, int height, float rotation) {
        GuiRender.push(graphics);
        GuiRender.translate(graphics, x, y);
        GuiRender.rotate(graphics, 180 + rotation);
        GuiRender.translate(graphics, -width / 2f, -height / 2f);
        draw(graphics, 0, 0, width, height);
        GuiRender.pop(graphics);
    }

    @Override
    public void drawWithLight(QuadBuffers bufferSource, PoseStack pose, int x, int y, int width, int height, int light) {
        drawWithLight(bufferSource, pose, x, y, width, height, light, WHITE);
    }

    @Override
    public void drawWithLight(QuadBuffers bufferSource, PoseStack pose, int x, int y, int width, int height, int light, int argb) {
        quad(bufferSource.getBuffer(renderType), pose.last(), x, y, x + width, y + height, 0, 0, 1, 1, argb, light);
    }

    @Override
    public void drawWithLight(QuadBuffers bufferSource, PoseStack pose, int x, int y, int width, int height,
                              int u, int v, int regionWidth, int regionHeight, int light) {
        float w = width(), h = height();
        quad(bufferSource.getBuffer(renderType), pose.last(), x, y, x + width, y + height,
                u / w, v / h, (u + regionWidth) / w, (v + regionHeight) / h, WHITE, light);
    }

    /** То же, но цвет у каждого угла свой — для плавной прозрачности. */
    public static void quad(VertexConsumer consumer, PoseStack.Pose pose, float x0, float y0, float x1, float y1,
                            float u0, float v0, float u1, float v1,
                            int topLeft, int topRight, int bottomLeft, int bottomRight, int light) {
        VertexUtil.vertex(consumer, pose, x0, y1, 0f, bottomLeft, u0, v1, light);
        VertexUtil.vertex(consumer, pose, x1, y1, 0f, bottomRight, u1, v1, light);
        VertexUtil.vertex(consumer, pose, x1, y0, 0f, topRight, u1, v0, light);
        VertexUtil.vertex(consumer, pose, x0, y0, 0f, topLeft, u0, v0, light);
    }

    /**
     * Плоский квад в плоскости z = 0 для RenderType.text (POSITION_COLOR_TEX_LIGHTMAP).
     */
    public static void quad(VertexConsumer consumer, PoseStack.Pose pose, float x0, float y0, float x1, float y1,
                            float u0, float v0, float u1, float v1, int argb, int light) {
        VertexUtil.vertex(consumer, pose, x0, y1, 0f, argb, u0, v1, light);
        VertexUtil.vertex(consumer, pose, x1, y1, 0f, argb, u1, v1, light);
        VertexUtil.vertex(consumer, pose, x1, y0, 0f, argb, u1, v0, light);
        VertexUtil.vertex(consumer, pose, x0, y0, 0f, argb, u0, v0, light);
    }
}
