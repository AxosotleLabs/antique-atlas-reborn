package net.axolabs.antique_atlas_reborn.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Поворот PoseStack: с 26.3 mulPose(Quaternionf) заменён на rotateDegrees(Axis, градусы). */
public final class PoseUtil {

    private PoseUtil() {
    }

    public static void rotate(PoseStack pose, Axis axis, float degrees) {
        //? if >=26.3 {
        /*pose.rotateDegrees(axis, degrees);
        *///?} else {
        pose.mulPose(axis.rotationDegrees(degrees));
        //?}
    }
}
