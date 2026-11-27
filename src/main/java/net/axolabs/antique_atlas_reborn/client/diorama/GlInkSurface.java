package net.axolabs.antique_atlas_reborn.client.diorama;

//? if <1.21.6 {
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.function.Predicate;

//? if >=1.21 {
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
//?} else {
/*import com.mojang.blaze3d.vertex.BufferBuilder;
*///?}

/**
 * Буферы акварели на старом GL-рендере (до 1.21.6): TextureTarget, core-шейдеры {@link AtlasShaders}, Tesselator.
 * Экранные буферы рисуются GuiGraphics текущего кадра в его проекции (scissor и LOD Diorama — как на экране),
 * свои — своей GuiGraphics без scissor и со своей ортопроекцией.
 */
final class GlInkSurface implements InkSurface {
    // ортопроекция GUI, как у GameRenderer
    private static final float GUI_NEAR = 1000, GUI_FAR = 21000, GUI_Z = -11000;

    private final boolean offscreen;
    private final float[] shaderColor = new float[4];
    private final Matrix4f savedProjection = new Matrix4f();
    private @Nullable VertexSorting savedSorting;
    private @Nullable TextureTarget raw, ink, previous;
    private @Nullable DynamicTexture mask;
    // своя GuiGraphics без scissor и со своим буфером вершин (для своих буферов), общий буфер мира не трогаем
    private @Nullable GuiGraphics offscreenGraphics;
    private @Nullable GuiGraphics graphics;
    private float guiWidth, guiHeight;

    // композиция квадом в мире (книга в руке): умножение на освещённую страницу
    private @Nullable RenderType page;
    private float pageMix, pageAmount;


    GlInkSurface(boolean offscreen) {
        this.offscreen = offscreen;
    }

    @Override
    public boolean ensure(int width, int height) {
        if (raw != null && raw.width == width && raw.height == height) return false;
        if (raw == null) {
            raw = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            ink = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            previous = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            raw.setFilterMode(GL11.GL_LINEAR);
            if (offscreen) {
                // в мире страница видна под углом и мельче буфера — линейная выборка вместо лесенки
                ink.setFilterMode(GL11.GL_LINEAR);
                previous.setFilterMode(GL11.GL_LINEAR);
            }
        } else {
            raw.resize(width, height, Minecraft.ON_OSX);
            ink.resize(width, height, Minecraft.ON_OSX);
            previous.resize(width, height, Minecraft.ON_OSX);
        }
        // прошлая композиция белая — кроссфейд с пустой бумаги
        previous.setClearColor(1, 1, 1, 1);
        previous.clear(Minecraft.ON_OSX);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        return true;
    }

    /** Цвет шейдера в 1; для своих буферов — ещё ортопроекция их GUI вместо проекции мира. */
    @Override
    public void begin(@Nullable GuiGraphics screen, float guiWidth, float guiHeight) {
        this.guiWidth = guiWidth;
        this.guiHeight = guiHeight;
        if (offscreen) {
            if (offscreenGraphics == null) offscreenGraphics = new OffscreenGraphics();
            graphics = offscreenGraphics;
        } else {
            graphics = screen;
        }
        if (graphics != null) graphics.flush();
        System.arraycopy(RenderSystem.getShaderColor(), 0, shaderColor, 0, 4);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (!offscreen) return;
        savedProjection.set(RenderSystem.getProjectionMatrix());
        savedSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, guiWidth, guiHeight, 0, GUI_NEAR, GUI_FAR), VertexSorting.ORTHOGRAPHIC_Z);
        var modelView = RenderSystem.getModelViewStack();
        //? if >=1.21 {
        modelView.pushMatrix();
        modelView.translation(0, 0, GUI_Z);
        //?} else {
        /*modelView.pushPose();
        modelView.setIdentity();
        modelView.translate(0, 0, GUI_Z);
        *///?}
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
    }

    @Override
    public boolean drawDiorama(Predicate<GuiGraphics> draw) {
        if (graphics == null) return false;
        raw.setClearColor(0, 0, 0, 0);
        raw.clear(Minecraft.ON_OSX);
        raw.bindWrite(true);
        var drawn = draw.test(graphics);
        graphics.flush();
        return drawn;
    }

    @Override
    public NativeImage mask() {
        if (mask == null) mask = new DynamicTexture(MASK_SIZE, MASK_SIZE, true);
        return mask.getPixels();
    }

    @Override
    public void uploadMask() {
        mask.upload();
        // DynamicTexture.upload() сбрасывает фильтр на NEAREST — без этого край разведанного режется ступенькой по чанкам
        mask.setFilter(true, false);
    }

    @Override
    public void composite(InkParams p) {
        var shader = AtlasShaders.dioramaInk;
        // белый: при умножении на страницу ничего не меняет
        ink.setClearColor(1, 1, 1, 1);
        ink.clear(Minecraft.ON_OSX);
        ink.bindWrite(true);
        RenderSystem.disableBlend();

        shader.setSampler("DioramaSampler", raw.getColorTextureId());
        shader.setSampler("MaskSampler", mask.getId());
        shader.safeGetUniform("GuiSize").set(p.guiWidth(), p.guiHeight());
        shader.safeGetUniform("MapCenter").set(p.centerX(), p.centerY());
        shader.safeGetUniform("PitchSin").set(p.pitchSin());
        shader.safeGetUniform("MaskScale").set(p.maskScale());
        shader.safeGetUniform("MaskOffset").set(p.maskOffsetX(), p.maskOffsetY());
        shader.safeGetUniform("FadeRect").set(p.fadeLeft(), p.fadeTop(), p.fadeRight(), p.fadeBottom());
        shader.safeGetUniform("FadeWidth").set(p.fadeWidth());
        shader.safeGetUniform("Circle").set(p.circleX(), p.circleY(), p.circleRadius(), p.circleFade());
        RenderSystem.setShader(() -> AtlasShaders.dioramaInk);

        //? if >=1.21 {
        var builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.addVertex(p.left(), p.top(), 0);
        builder.addVertex(p.left(), p.bottom(), 0);
        builder.addVertex(p.right(), p.bottom(), 0);
        builder.addVertex(p.right(), p.top(), 0);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        //?} else {
        /*var builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.vertex(p.left(), p.top(), 0).endVertex();
        builder.vertex(p.left(), p.bottom(), 0).endVertex();
        builder.vertex(p.right(), p.bottom(), 0).endVertex();
        builder.vertex(p.right(), p.top(), 0).endVertex();
        BufferUploader.drawWithShader(builder.end());
        *///?}
    }

    @Override
    public void end() {
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        RenderSystem.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics = null;
        if (!offscreen) return;
        RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
        //? if >=1.21 {
        RenderSystem.getModelViewStack().popMatrix();
        //?} else {
        /*RenderSystem.getModelViewStack().popPose();
        *///?}
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    @Override
    public void swap() {
        var swap = previous;
        previous = ink;
        ink = swap;
    }

    @Override
    public void blit(GuiGraphics graphics, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float mix, float amount) {
        if (!applyBlit(mix, amount)) return;
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        // HUD рисует слои со сдвигом по Z: квад на z=0 оказался бы «за» бумагой миникарты и не прошёл бы тест глубины
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(() -> AtlasShaders.dioramaBlit);
        //? if >=1.21 {
        var builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        builder.addVertex(x0, y0, 0).setUv(u0, v0);
        builder.addVertex(x0, y1, 0).setUv(u0, v1);
        builder.addVertex(x1, y1, 0).setUv(u1, v1);
        builder.addVertex(x1, y0, 0).setUv(u1, v0);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        //?} else {
        /*var builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        builder.vertex(x0, y0, 0).uv(u0, v0).endVertex();
        builder.vertex(x0, y1, 0).uv(u0, v1).endVertex();
        builder.vertex(x1, y1, 0).uv(u1, v1).endVertex();
        builder.vertex(x1, y0, 0).uv(u1, v0).endVertex();
        BufferUploader.drawWithShader(builder.end());
        *///?}
        resetBlendMode();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    @Override
    public void drawPage(PoseStack pose, QuadBuffers buffer, float x0, float y0, float x1, float y1, float mix, float amount) {
        pageMix = mix;
        pageAmount = amount;
        if (page == null) page = DioramaRenderTypes.page("diorama_in_hand_" + System.identityHashCode(this), () -> applyBlit(pageMix, pageAmount));
        var matrix = pose.last().pose();
        var consumer = buffer.getBuffer(page);
        //? if >=1.21 {
        consumer.addVertex(matrix, x0, y0, 0).setUv(0, 1);
        consumer.addVertex(matrix, x0, y1, 0).setUv(0, 0);
        consumer.addVertex(matrix, x1, y1, 0).setUv(1, 0);
        consumer.addVertex(matrix, x1, y0, 0).setUv(1, 1);
        //?} else {
        /*consumer.vertex(matrix, x0, y0, 0).uv(0, 1).endVertex();
        consumer.vertex(matrix, x0, y1, 0).uv(0, 0).endVertex();
        consumer.vertex(matrix, x1, y1, 0).uv(1, 0).endVertex();
        consumer.vertex(matrix, x1, y0, 0).uv(1, 1).endVertex();
        *///?}
    }

    @Override
    public void close() {
        if (raw != null) raw.destroyBuffers();
        if (ink != null) ink.destroyBuffers();
        if (previous != null) previous.destroyBuffers();
        if (mask != null) mask.close();
        raw = ink = previous = null;
        mask = null;
    }

    /**
     * Умножение задано в diorama_blit.json (иначе ShaderInstance при apply() сам выключает смешивание),
     * но его BlendMode остаётся в статическом кэше BlendMode.lastApplied: ванильные шейдеры потом сверяются с ним,
     * не восстанавливают смешивание, и умножение утекает в мир (чёрный экран). Сбрасываем кэш на непрозрачный.
     */
    static void resetBlendMode() {
        new BlendMode().apply();
    }

    /** Текстуры и униформы шейдера diorama_blit; false — композиции нет. */
    private boolean applyBlit(float mix, float amount) {
        var shader = AtlasShaders.dioramaBlit;
        if (shader == null || ink == null) return false;
        shader.setSampler("CurrentSampler", ink.getColorTextureId());
        shader.setSampler("PreviousSampler", previous.getColorTextureId());
        shader.safeGetUniform("Mix").set(mix);
        shader.safeGetUniform("Amount").set(amount);
        return true;
    }

    /** GuiGraphics для своих буферов: свой буфер вершин и без scissor (его Diorama считает по окну, а буфер не окно). */
    private static final class OffscreenGraphics extends GuiGraphics {
        OffscreenGraphics() {
            //? if >=1.21 {
            super(Minecraft.getInstance(), MultiBufferSource.immediate(new ByteBufferBuilder(1536)));
            //?} else {
            /*super(Minecraft.getInstance(), MultiBufferSource.immediate(new BufferBuilder(1536)));
            *///?}
        }

        @Override
        public void enableScissor(int minX, int minY, int maxX, int maxY) {
        }

        @Override
        public void disableScissor() {
        }
    }
}
//?}
