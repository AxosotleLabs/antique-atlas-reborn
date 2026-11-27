package net.axolabs.antique_atlas_reborn.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axolabs.antique_atlas_reborn.client.AtlasInHand;
import net.axolabs.antique_atlas_reborn.client.OverlayRenderer;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Атлас в руке рисуется как карта (AtlasInHand). Цель миксина и её API менялись:
// до 1.21.9 — ItemInHandRenderer + MultiBufferSource; 1.21.9…26.2 — SubmitNodeCollector
// (с 26.2 метод submitArmWithItem); с 26.3 — FirstPersonHandsAndItemsRenderer со снимком игрока PlayerRenderState.
//? if >=26.3 {
/*import net.axolabs.antique_atlas_reborn.client.render.WorldQuadBuffer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Unique
    private final OverlayRenderer antique_atlas_reborn$overlay = new OverlayRenderer();
    @Unique
    private final WorldQuadBuffer antique_atlas_reborn$buffer = new WorldQuadBuffer();

    @Shadow
    protected abstract void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector collector, int light, float equippedProgress,
                                            float swingProgress, HumanoidArm arm, PlayerRenderState playerState);

    @Shadow
    protected abstract float calculateMapTilt(float pitch);

    @Shadow
    protected abstract void renderMapHand(PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidArm arm, PlayerRenderState playerState);

    @Inject(
            method = "submitArmWithItem",
            at = @At("HEAD"),
            cancellable = true
    )
    private void antique_atlas_reborn$renderAtlas(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTicks,
                                                  float pitch, InteractionHand hand, float swingProgress, ItemStack stack, float equippedProgress,
                                                  PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        var avatar = playerState.avatarRenderState;
        if (!stack.is(ItemRegistries.ATLAS.get()) || state.isScoping || avatar == null) return;

        var mainHand = hand == InteractionHand.MAIN_HAND;
        var arm = mainHand ? avatar.mainArm : avatar.mainArm.getOpposite();
        Runnable book = () -> {
            antique_atlas_reborn$overlay.drawOverlay(poseStack, antique_atlas_reborn$buffer, light, stack);
            antique_atlas_reborn$buffer.submit(collector);
        };

        poseStack.pushPose();
        if (mainHand && state.offHandItem.isEmpty()) {
            AtlasInHand.twoHanded(poseStack, calculateMapTilt(pitch), equippedProgress, swingProgress, avatar.isInvisible, () -> {
                renderMapHand(poseStack, collector, light, HumanoidArm.RIGHT, playerState);
                renderMapHand(poseStack, collector, light, HumanoidArm.LEFT, playerState);
            }, book);
        } else {
            AtlasInHand.oneHanded(poseStack, arm, equippedProgress, swingProgress, avatar.isInvisible,
                    () -> renderPlayerArm(poseStack, collector, light, equippedProgress, swingProgress, arm, playerState), book);
        }
        poseStack.popPose();
        ci.cancel();
    }
}
*///?} else {
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
//? if >=26.2 {
/*import net.axolabs.antique_atlas_reborn.client.render.WorldQuadBuffer;
*///?} elif >=1.21.9 {
/*import net.minecraft.client.Minecraft;
*///?}

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Unique
    private final OverlayRenderer antique_atlas_reborn$overlay = new OverlayRenderer();
    //? if >=26.2 {
    /*@Unique
    private final WorldQuadBuffer antique_atlas_reborn$buffer = new WorldQuadBuffer();
    *///?}

    @Shadow
    private ItemStack offHandItem;

    @Shadow
    protected abstract float calculateMapTilt(float pitch);

    //? if >=1.21.9 {
    /*@Shadow
    protected abstract void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector buffer, int light, float equippedProgress, float swingProgress, HumanoidArm arm);

    @Shadow
    protected abstract void renderMapHand(PoseStack poseStack, SubmitNodeCollector buffer, int light, HumanoidArm arm);
    *///?} else {
    @Shadow
    protected abstract void renderPlayerArm(PoseStack poseStack, MultiBufferSource buffer, int light, float equippedProgress, float swingProgress, HumanoidArm arm);

    @Shadow
    protected abstract void renderMapHand(PoseStack poseStack, MultiBufferSource buffer, int light, HumanoidArm arm);
    //?}

    //? if >=26.2 {
    /*@Inject(
            method = "submitArmWithItem",
            at = @At("HEAD"),
            cancellable = true
    )
    *///?} else {
    @Inject(
            method = "renderArmWithItem",
            at = @At("HEAD"),
            cancellable = true
    )
    //?}
    private void antique_atlas_reborn$renderAtlas(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
                                                  float swingProgress, ItemStack stack, float equippedProgress, PoseStack poseStack,
                                                  //? if >=1.21.9 {
                                                  /*SubmitNodeCollector buffer, int light, CallbackInfo ci) {
                                                  *///?} else {
                                                  MultiBufferSource buffer, int light, CallbackInfo ci) {
                                                  //?}
        if (!stack.is(ItemRegistries.ATLAS.get()) || player.isScoping()) return;

        var mainHand = hand == InteractionHand.MAIN_HAND;
        var arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        Runnable book = () -> {
            //? if >=26.2 {
            /*antique_atlas_reborn$overlay.drawOverlay(poseStack, antique_atlas_reborn$buffer, light, stack);
            antique_atlas_reborn$buffer.submit(buffer);
            *///?} elif >=1.21.9 {
            /*// книга пишет в общий буфер кадра: он сбрасывается после руки той же проекцией руки (GameRenderer.renderLevel)
            QuadBuffers quads = Minecraft.getInstance().renderBuffers().bufferSource()::getBuffer;
            antique_atlas_reborn$overlay.drawOverlay(poseStack, quads, light, stack);
            *///?} else {
            QuadBuffers quads = buffer::getBuffer;
            antique_atlas_reborn$overlay.drawOverlay(poseStack, quads, light, stack);
            //?}
        };

        poseStack.pushPose();
        if (mainHand && offHandItem.isEmpty()) {
            AtlasInHand.twoHanded(poseStack, calculateMapTilt(pitch), equippedProgress, swingProgress, player.isInvisible(), () -> {
                renderMapHand(poseStack, buffer, light, HumanoidArm.RIGHT);
                renderMapHand(poseStack, buffer, light, HumanoidArm.LEFT);
            }, book);
        } else {
            AtlasInHand.oneHanded(poseStack, arm, equippedProgress, swingProgress, player.isInvisible(),
                    () -> renderPlayerArm(poseStack, buffer, light, equippedProgress, swingProgress, arm), book);
        }
        poseStack.popPose();
        ci.cancel();
    }
}
//?}
