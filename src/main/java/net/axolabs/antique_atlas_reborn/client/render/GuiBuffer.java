package net.axolabs.antique_atlas_reborn.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;

//? if >=1.21.6 {
/*import org.joml.Matrix4f;
*///?}

/**
 * Квады через {@link QuadBuffers} в GUI. До 1.21.6 — буфер самой GuiGraphics; с 1.21.6 GUI не принимает вершины напрямую,
 * и {@link GuiQuadBuffer} копит квады по текстурам, а в {@link #end} отдаёт их в GuiRenderState.
 * Поза ({@link #pose}) — текущая поза GUI: вершины переводятся в экранные координаты сразу при добавлении.
 */
public final class GuiBuffer {
    /** Полная яркость (LightTexture.FULL_BRIGHT, с 26.1 — LightCoordsUtil): GUI не освещается. */
    public static final int FULL_BRIGHT = 0xF000F0;
    //? if >=1.21.6 {
    /*private static final GuiQuadBuffer BUFFER = new GuiQuadBuffer();
    *///?}


    private GuiBuffer() {
    }

    public static QuadBuffers begin(GuiGraphics graphics) {
        //? if >=1.21.6 {
        /*BUFFER.begin();
        return BUFFER;
        *///?} else {
        return graphics.bufferSource()::getBuffer;
        //?}
    }

    /** Нарисовать накопленное — до смены scissor и тонировки. */
    public static void end(GuiGraphics graphics, QuadBuffers buffer) {
        //? if >=1.21.6 {
        /*if (buffer instanceof GuiQuadBuffer quads) quads.submit(graphics);
        *///?} else {
        graphics.flush();
        //?}
    }

    /** PoseStack с текущей позой GUI. */
    public static PoseStack pose(GuiGraphics graphics) {
        //? if >=1.21.6 {
        /*var m = graphics.pose();
        var pose = new PoseStack();
        pose.last().pose().set(new Matrix4f(
                m.m00(), m.m01(), 0, 0,
                m.m10(), m.m11(), 0, 0,
                0, 0, 1, 0,
                m.m20(), m.m21(), 0, 1));
        return pose;
        *///?} else {
        return graphics.pose();
        //?}
    }
}
