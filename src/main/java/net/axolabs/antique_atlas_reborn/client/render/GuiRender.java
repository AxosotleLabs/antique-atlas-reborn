package net.axolabs.antique_atlas_reborn.client.render;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

//? if >=1.21.6 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
//?}

/**
 * GUI-рисование, одинаковое на всех версиях. До 1.21.6 тонировка — цвет шейдера RenderSystem, позы — PoseStack;
 * с 1.21.6 GUI собирается в GuiRenderState: цвет передаётся в каждый blit, поза — Matrix3x2fStack,
 * блендинг у GUI всегда включён.
 */
public final class GuiRender {
    public static final int WHITE = 0xFFFFFFFF;

    //? if >=1.21.6 {
    /*private static int color = WHITE;
    *///?}


    private GuiRender() {
    }

    /** Тонировка следующих blit-ов (как RenderSystem.setShaderColor). */
    public static void color(float r, float g, float b, float a) {
        //? if >=1.21.6 {
        /*color = argb(r, g, b, a);
        *///?} else {
        RenderSystem.setShaderColor(r, g, b, a);
        //?}
    }

    public static void resetColor() {
        color(1, 1, 1, 1);
    }

    /** Текущая тонировка ARGB. */
    public static int color() {
        //? if >=1.21.6 {
        /*return color;
        *///?} else {
        var c = RenderSystem.getShaderColor();
        return argb(c[0], c[1], c[2], c[3]);
        //?}
    }

    public static void enableBlend() {
        //? if <1.21.6 {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        //?}
    }

    public static void disableBlend() {
        //? if <1.21.6 {
        RenderSystem.disableBlend();
        //?}
    }

    /** Прямоугольник (x, y, width, height) из области (u, v, regionWidth, regionHeight) текстуры textureWidth x textureHeight. */
    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                            float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        //? if >=1.21.6 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, regionWidth, regionHeight,
                textureWidth, textureHeight, color);
        *///?} else {
        graphics.blit(texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
        //?}
    }

    public static void push(GuiGraphics graphics) {
        //? if >=1.21.6 {
        /*graphics.pose().pushMatrix();
        *///?} else {
        graphics.pose().pushPose();
        //?}
    }

    public static void pop(GuiGraphics graphics) {
        //? if >=1.21.6 {
        /*graphics.pose().popMatrix();
        *///?} else {
        graphics.pose().popPose();
        //?}
    }

    public static void translate(GuiGraphics graphics, float x, float y) {
        //? if >=1.21.6 {
        /*graphics.pose().translate(x, y);
        *///?} else {
        graphics.pose().translate(x, y, 0);
        //?}
    }

    public static void scale(GuiGraphics graphics, float x, float y) {
        //? if >=1.21.6 {
        /*graphics.pose().scale(x, y);
        *///?} else {
        graphics.pose().scale(x, y, 1);
        //?}
    }

    /** Поворот по часовой стрелке (экранная ось Y вниз), в градусах. */
    public static void rotate(GuiGraphics graphics, float degrees) {
        //? if >=1.21.6 {
        /*graphics.pose().rotate(degrees * Mth.DEG_TO_RAD);
        *///?} else {
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        //?}
    }

    public static int argb(float r, float g, float b, float a) {
        return channel(a) << 24 | channel(r) << 16 | channel(g) << 8 | channel(b);
    }

    private static int channel(float value) {
        return Mth.clamp(Math.round(value * 255), 0, 255);
    }
}
