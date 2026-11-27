package net.axolabs.antique_atlas_reborn.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axolabs.antique_atlas_reborn.client.belt.AtlasBeltRenderer;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Клиентская часть Curios: атлас в слоте висит на поясе. Грузится только на клиенте и только с Curios. */
public final class CuriosClientCompat {

    private CuriosClientCompat() {
    }

    public static void registerRenderer() {
        CuriosRendererRegistry.register(ItemRegistries.ATLAS.get(), () -> new ICurioRenderer() {
            @Override
            public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack pose,
                                                                                RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light,
                                                                                float limbSwing, float limbSwingAmount, float partialTicks,
                                                                                float ageInTicks, float netHeadYaw, float headPitch) {
                if (!AccessoryUtil.ATLAS_SLOT.equals(ctx.identifier())) return;
                AtlasBeltRenderer.render(pose, buffers, light, ctx.entity(), parent.getModel(), partialTicks);
            }
        });
    }
}
