package net.axolabs.antique_atlas_reborn.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.axolabs.antique_atlas_reborn.client.render.PoseUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Атлас в руке как карта: двумя руками, если вторая рука пуста, иначе одной. Позы те же, что у ванильной карты;
 * руки и книгу рисует вызывающий миксин (их API меняется от версии к версии), здесь только преобразования.
 */
public final class AtlasInHand {

    private AtlasInHand() {
    }

    /** tilt — ванильный calculateMapTilt(pitch). */
    public static void twoHanded(PoseStack pose, float tilt, float equippedProgress, float swingProgress, boolean invisible,
                                 Runnable mapHands, Runnable book) {
        var sqrtSwing = Mth.sqrt(swingProgress);
        var lift = -0.2F * Mth.sin(swingProgress * Mth.PI);
        var push = -0.4F * Mth.sin(sqrtSwing * Mth.PI);
        pose.translate(0.0F, -lift / 2.0F, push);
        pose.translate(0.0F, 0.04F + equippedProgress * -1.2F + tilt * -0.5F, -0.72F);
        PoseUtil.rotate(pose, Axis.XP, tilt * -85.0F);
        if (!invisible) {
            pose.pushPose();
            PoseUtil.rotate(pose, Axis.YP, 90.0F);
            mapHands.run();
            pose.popPose();
        }

        // Y180 * Z180 == X180
        PoseUtil.rotate(pose, Axis.XP, 180.0F);
        pose.scale(0.23F, 0.23F, 0.23F);
        pose.translate(-1.8D, -0.7D, 0.0D);
        pose.scale(0.0078125F, 0.0078125F, 0.0078125F);
        book.run();
    }

    public static void oneHanded(PoseStack pose, HumanoidArm arm, float equippedProgress, float swingProgress, boolean invisible,
                                 Runnable playerArm, Runnable book) {
        var side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        pose.translate(side * 0.125F, -0.125D, 0.0D);
        if (!invisible) {
            pose.pushPose();
            PoseUtil.rotate(pose, Axis.ZP, side * 10.0F);
            playerArm.run();
            pose.popPose();
        }

        pose.translate(side * 0.51F, -0.08F + equippedProgress * -1.2F, -0.75D);
        var sqrtSwing = Mth.sqrt(swingProgress);
        var swing = Mth.sin(sqrtSwing * Mth.PI);
        pose.translate(side * -0.5F * swing, 0.4F * Mth.sin(sqrtSwing * Mth.TWO_PI) - 0.3F * swing, -0.3F * Mth.sin(swingProgress * Mth.PI));
        PoseUtil.rotate(pose, Axis.XP, swing * -45.0F);
        PoseUtil.rotate(pose, Axis.YP, side * swing * -30.0F);

        PoseUtil.rotate(pose, Axis.XP, 180.0F);
        pose.scale(0.38F, 0.38F, 0.38F);
        pose.translate(-0.75D, -0.5D, 0.0D);
        pose.scale(0.0078125F * 0.4F, 0.0078125F * 0.4F, 0.0078125F * 0.4F);
        book.run();
    }
}
