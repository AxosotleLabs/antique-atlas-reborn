package net.axolabs.antique_atlas_reborn.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Вершина позиция-цвет-UV-свет: с 1.20.5 — цепочка addVertex/setColor/setUv/setLight, в 1.20.1 — vertex/color/uv/uv2/endVertex. */
public final class VertexUtil {

    private VertexUtil() {
    }

    public static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int argb, float u, float v, int light) {
        //? if >=1.20.5 {
        consumer.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setLight(light);
        //?} else {
        /*consumer.vertex(pose.pose(), x, y, z).color(argb).uv(u, v).uv2(light).endVertex();
        *///?}
    }
}
