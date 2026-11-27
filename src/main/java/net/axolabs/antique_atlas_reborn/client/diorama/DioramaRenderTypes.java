package net.axolabs.antique_atlas_reborn.client.diorama;

//? if <1.21.6 {
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.minecraft.client.renderer.RenderType;

/** RenderType'ы диорамы в мире (книга в руке), старый GL-рендер (с 1.21.6 — {@link AtlasShaders#page}). Наследуемся только ради доступа к shard'ам RenderStateShard. */
public final class DioramaRenderTypes extends RenderType {
    // акварель на бумаге: цвет страницы (уже освещённой) умножается на диораму — свет книги сохраняется
    private static final TransparencyStateShard MULTIPLY = new TransparencyStateShard(AntiqueAtlasReborn.MODID + "_multiply", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
    }, () -> {
        GlInkSurface.resetBlendMode();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });


    private DioramaRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling,
                               boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    /**
     * Готовая композиция диорамы квадом POSITION_TEX с умножением на страницу.
     * Текстуры — буферы, а не ResourceLocation: их и униформы шейдера diorama_blit выставляет bind при отрисовке.
     */
    public static RenderType page(String name, Runnable bind) {
        return create(AntiqueAtlasReborn.MODID + "_" + name, DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> AtlasShaders.dioramaBlit))
                        .setTextureState(new EmptyTextureStateShard(bind, () -> {
                        }))
                        .setTransparencyState(MULTIPLY)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .createCompositeState(false));
    }
}
//?}
