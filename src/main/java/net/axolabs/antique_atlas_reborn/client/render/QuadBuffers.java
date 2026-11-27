package net.axolabs.antique_atlas_reborn.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;

/**
 * Куда атлас пишет свои квады: вершины по RenderType. Свой интерфейс вместо MultiBufferSource
 * (его нет с 26.2): до 26.2 это просто {@code bufferSource::getBuffer}, в GUI 1.21.6+ — {@link GuiQuadBuffer},
 * в мире 26.2+ — {@link WorldQuadBuffer}.
 */
@FunctionalInterface
public interface QuadBuffers {

    VertexConsumer getBuffer(RenderType type);
}
