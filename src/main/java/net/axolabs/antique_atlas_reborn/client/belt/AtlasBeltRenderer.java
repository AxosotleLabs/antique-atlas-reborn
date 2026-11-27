package net.axolabs.antique_atlas_reborn.client.belt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Атлас в слоте аксессуара (Curios / Accessories): сзади на левой половине пояса, на кольце, впритык к спине.
 * Кольцо и книга качаются двойным маятником {@link AtlasBeltSwing}: кольцо от спины, книга от низа кольца.
 */
public final class AtlasBeltRenderer {
    public static final ResourceLocation TEXTURE = AntiqueAtlasReborn.prefix("textures/entity/atlas_belt.png");
    // книга чуть меньше книг Iron's (у них 0.625 от предмета)
    private static final float BOOK_SCALE = 0.55F;
    // поверх брони кольцо и книга отходят от спины на её толщину
    private static final float ARMOR_OFFSET = 0.6F;
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    private static final Vector3f TOP = new Vector3f();
    private static final Vector3f BOTTOM = new Vector3f();
    private static final Vector3f BOOK = new Vector3f();
    private static final Vector3f RING_DIRECTION = new Vector3f();
    private static final Quaternionf ROTATION = new Quaternionf();
    private static AtlasBeltModel model;


    private AtlasBeltRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, EntityModel<?> parent, float partialTick) {
        if (!(parent instanceof HumanoidModel<?> humanoid)) return;
        if (model == null) model = AtlasBeltModel.create();

        var armored = !entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty() || !entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        var swing = AtlasBeltSwing.of(entity, humanoid.body.xRot, humanoid.leftLeg.xRot - humanoid.body.xRot, armored ? ARMOR_OFFSET : 0);
        var consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        swing.point(0, partialTick, TOP);
        swing.point(1, partialTick, BOTTOM);
        swing.point(2, partialTick, BOOK);
        direction(RING_DIRECTION.set(BOTTOM).sub(TOP));
        direction(BOOK.sub(BOTTOM));

        pose.pushPose();
        humanoid.body.translateAndRotate(pose);

        pose.pushPose();
        pose.translate(TOP.x / 16, TOP.y / 16, TOP.z / 16);
        pose.mulPose(ROTATION.rotationTo(UP, RING_DIRECTION));
        model.ring.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        // книга за угол на нижней перекладине кольца и качается от неё сама; нога, уходя назад, отодвигает её
        RING_DIRECTION.mul((AtlasBeltModel.RING_HEIGHT - AtlasBeltModel.RING / 2) / 16);
        pose.translate(TOP.x / 16 + RING_DIRECTION.x, TOP.y / 16 + RING_DIRECTION.y, TOP.z / 16 + RING_DIRECTION.z);
        pose.mulPose(ROTATION.rotationTo(UP, BOOK));
        pose.mulPose(Axis.XP.rotation(swing.leg(partialTick)));
        pose.mulPose(Axis.YP.rotation(swing.twist(partialTick)));
        pose.mulPose(Axis.ZP.rotation(AtlasBeltModel.BOOK_TILT));
        pose.scale(BOOK_SCALE, BOOK_SCALE, BOOK_SCALE);
        model.book.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);

        pose.popPose();
    }

    /** Направление звена: в спину не наклоняется. */
    private static void direction(Vector3f v) {
        if (v.z < 0) v.z = 0;
        if (v.lengthSquared() < 1.0E-6F) v.set(UP);
        v.normalize();
    }
}
