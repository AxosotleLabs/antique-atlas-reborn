package net.axolabs.antique_atlas_reborn.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import net.axolabs.antique_atlas_reborn.client.belt.AtlasBeltRenderer;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Клиентская часть Accessories: атлас в слоте висит на поясе. Грузится только на клиенте и только с Accessories. */
public final class AccessoriesClientCompat {

    private AccessoriesClientCompat() {
    }

    public static void registerRenderer() {
        AccessoriesRendererRegistry.registerRenderer(ItemRegistries.ATLAS.get(), () -> new AccessoryRenderer() {
            @Override
            public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack pose, EntityModel<M> model,
                                                        MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
                                                        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                if (!AccessoryUtil.ATLAS_SLOT.equals(reference.slotName())) return;
                AtlasBeltRenderer.render(pose, buffers, light, reference.entity(), model, partialTicks);
            }
        });
    }
}
