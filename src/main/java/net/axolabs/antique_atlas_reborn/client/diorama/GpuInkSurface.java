package net.axolabs.antique_atlas_reborn.client.diorama;

//? if >=1.21.6 {
/*import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import static net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn.prefix;

//? if >=26.3 {
/^import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector4f;

import java.util.Optional;
^///?} elif >=26.2 {
/^import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.joml.Vector4f;

import java.util.Optional;
^///?} elif >=26.1 {
/^import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalInt;
^///?} else {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import net.minecraft.client.gui.render.state.GuiRenderState;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalInt;
//?}

// Буферы акварели на RenderPipeline (1.21.6+). GUI здесь собирается в GuiRenderState и рисуется позже,
// поэтому диорама рисуется заранее: Diorama отдаёт свои элементы GUI в нашу GuiRenderState (своя GuiGraphics без scissor),
// мы рисуем их сами в свою текстуру своей ортопроекцией; акварель — полноэкранный проход AtlasShaders.INK;
// на страницу — свой элемент GUI (AtlasShaders.PAGE_GUI) или RenderType в мире (AtlasShaders.PAGE_WORLD),
// униформы Mix/Amount — в цвете вершин. Все различия GPU-API версий — в маленьких методах внизу.
final class GpuInkSurface implements InkSurface {
    private static final int TARGET_USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;
    // std140: три vec4, три vec2, три float
    private static final int INK_PARAMS_SIZE = 96;
    private static final int MATRIX_SIZE = 64;
    // элементы диорамы — около z = 0; сдвиг внутрь отрезка глубины ортопроекции
    private static final float DEPTH = -100;

    private final InkTexture raw = new InkTexture();
    private final InkTexture ink = new InkTexture();
    private final InkTexture previous = new InkTexture();
    private final InkTexture mask = new InkTexture();
    private final GuiRenderState state = new GuiRenderState();
    private final ByteBufferBuilder vertices = new ByteBufferBuilder(786432);
    private @Nullable NativeImage maskPixels;
    private @Nullable GpuBuffer inkParams;
    private @Nullable GpuBuffer projection;
    private @Nullable OffscreenGraphics graphics;
    private int width, height;
    private float guiWidth, guiHeight;

    // книга в руке: композиции в TextureManager (их берёт RenderType), Mix/Amount — в цвете вершин
    private @Nullable RenderType page;
    private @Nullable ResourceLocation currentId, previousId;


    @Override
    public boolean ensure(int width, int height) {
        if (raw.exists() && this.width == width && this.height == height) return false;
        this.width = width;
        this.height = height;
        raw.create("raw", width, height);
        ink.create("ink", width, height);
        previous.create("previous", width, height);
        // прошлая композиция белая — кроссфейд с пустой бумаги
        clear(previous.getTexture(), 1, 1, 1, 1);
        return true;
    }

    @Override
    public void begin(@Nullable GuiGraphics screen, float guiWidth, float guiHeight) {
        this.guiWidth = guiWidth;
        this.guiHeight = guiHeight;
    }

    @Override
    public boolean drawDiorama(Predicate<GuiGraphics> draw) {
        if (graphics == null) graphics = new OffscreenGraphics(state);
        clear(raw.getTexture(), 0, 0, 0, 0);
        boolean drawn;
        try {
            drawn = draw.test(graphics);
            if (drawn) drawElements();
        } finally {
            state.reset();
        }
        return drawn;
    }

    @Override
    public NativeImage mask() {
        if (maskPixels == null) {
            maskPixels = new NativeImage(MASK_SIZE, MASK_SIZE, true);
            mask.create("mask", MASK_SIZE, MASK_SIZE);
        }
        return maskPixels;
    }

    @Override
    public void uploadMask() {
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(mask.getTexture(), Objects.requireNonNull(maskPixels));
    }

    @Override
    public void composite(InkParams p) {
        var device = RenderSystem.getDevice();
        if (inkParams == null) inkParams = device.createBuffer(() -> "Atlas diorama ink", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, INK_PARAMS_SIZE);
        try (var stack = MemoryStack.stackPush()) {
            var data = Std140Builder.onStack(stack, INK_PARAMS_SIZE)
                    .putVec4(p.left(), p.top(), p.right(), p.bottom())
                    .putVec4(p.fadeLeft(), p.fadeTop(), p.fadeRight(), p.fadeBottom())
                    .putVec4(p.circleX(), p.circleY(), p.circleRadius(), p.circleFade())
                    .putVec2(p.guiWidth(), p.guiHeight())
                    .putVec2(p.centerX(), p.centerY())
                    .putVec2(p.maskOffsetX(), p.maskOffsetY())
                    .putFloat(p.pitchSin())
                    .putFloat(p.maskScale())
                    .putFloat(p.fadeWidth())
                    .get();
            device.createCommandEncoder().writeToBuffer(inkParams.slice(), data);
        }
        var linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        try (var pass = pass("Atlas diorama ink", ink.getTextureView())) {
            pipeline(pass, AtlasShaders.INK);
            pass.setUniform("InkParams", inkParams);
            texture(pass, "DioramaSampler", raw.getTextureView(), linear);
            texture(pass, "MaskSampler", mask.getTextureView(), linear);
            fullscreen(pass);
        }
    }

    @Override
    public void end() {
    }

    @Override
    public void swap() {
        ink.swap(previous);
    }

    @Override
    public void blit(GuiGraphics graphics, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float mix, float amount) {
        var linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        var pose = new Matrix3x2f(graphics.pose());
        //? if neoforge {
        var scissor = graphics.peekScissorStack();
        //?} else {
        /^var scissor = graphics.scissorStack.peek();
        ^///?}
        int left = (int) Math.floor(x0), top = (int) Math.floor(y0);
        var bounds = new ScreenRectangle(left, top, (int) Math.ceil(x1) - left, (int) Math.ceil(y1) - top).transformMaxBounds(pose);
        var element = new PageState(TextureSetup.doubleTexture(ink.getTextureView(), linear, previous.getTextureView(), linear),
                pose, x0, y0, x1, y1, u0, v0, u1, v1, color(mix, amount), scissor, scissor != null ? scissor.intersection(bounds) : bounds);
        //? if neoforge {
        graphics.submitGuiElementRenderState(element);
        //?} else {
        /^graphics.guiRenderState.submitGuiElement(element);
        ^///?}
    }

    @Override
    public void drawPage(PoseStack pose, QuadBuffers buffer, float x0, float y0, float x1, float y1, float mix, float amount) {
        if (page == null) {
            var textures = Minecraft.getInstance().getTextureManager();
            var name = "diorama_in_hand_" + Integer.toHexString(System.identityHashCode(this));
            currentId = prefix(name + "_current");
            previousId = prefix(name + "_previous");
            textures.register(currentId, ink);
            textures.register(previousId, previous);
            page = AtlasShaders.page(name, currentId, previousId);
        }
        var matrix = pose.last().pose();
        var color = color(mix, amount);
        var consumer = buffer.getBuffer(page);
        consumer.addVertex(matrix, x0, y0, 0).setUv(0, 1).setColor(color);
        consumer.addVertex(matrix, x0, y1, 0).setUv(0, 0).setColor(color);
        consumer.addVertex(matrix, x1, y1, 0).setUv(1, 0).setColor(color);
        consumer.addVertex(matrix, x1, y0, 0).setUv(1, 1).setColor(color);
    }

    @Override
    public void close() {
        var textures = Minecraft.getInstance().getTextureManager();
        // зарегистрированные закрывает TextureManager
        if (currentId != null) textures.release(currentId);
        else ink.close();
        if (previousId != null) textures.release(previousId);
        else previous.close();
        currentId = previousId = null;
        page = null;
        raw.close();
        mask.close();
        if (maskPixels != null) maskPixels.close();
        maskPixels = null;
        if (inkParams != null) inkParams.close();
        if (projection != null) projection.close();
        inkParams = projection = null;
        vertices.close();
    }

    // Mix — в красном, Amount — в альфе: униформ у элемента GUI нет
    private static int color(float mix, float amount) {
        return Math.round(amount * 255) << 24 | Math.round(mix * 255) << 16;
    }

    // элементы Diorama из нашей GuiRenderState — в сырой буфер, как их нарисовал бы GuiRenderer, но без scissor
    private void drawElements() {
        var draws = new ArrayList<Draw>();
        var builder = new Batch[1];
        GuiRenderState.TraverseRange[] ranges = {GuiRenderState.TraverseRange.BEFORE_BLUR, GuiRenderState.TraverseRange.AFTER_BLUR};
        for (var range : ranges) {
            state.forEachElement(element -> {
                var batch = builder[0];
                if (batch == null || batch.pipeline != element.pipeline() || !batch.textures.equals(element.textureSetup())) {
                    if (batch != null) batch.finish(draws);
                    batch = builder[0] = new Batch(element.pipeline(), element.textureSetup(), newBuilder(vertices, element.pipeline()));
                }
                element.buildVertices(batch.builder);
            }, range);
        }
        if (builder[0] != null) builder[0].finish(draws);
        if (draws.isEmpty()) return;

        var device = RenderSystem.getDevice();
        if (projection == null) projection = device.createBuffer(() -> "Atlas diorama projection", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, MATRIX_SIZE);
        try (var stack = MemoryStack.stackPush()) {
            var data = Std140Builder.onStack(stack, MATRIX_SIZE).putMat4f(new Matrix4f().setOrtho(0, guiWidth, guiHeight, 0, -1000, 1000)).get();
            device.createCommandEncoder().writeToBuffer(projection.slice(), data);
        }
        var transforms = transforms(new Matrix4f().translation(0, 0, DEPTH));
        // индексы — общие буферы RenderSystem; берутся до прохода, с запасом на самую большую отрисовку
        var indexCount = 0;
        for (var draw : draws) indexCount = Math.max(indexCount, draw.indexCount);
        var indices = new ArrayList<Indices>(draws.size());
        for (var draw : draws) indices.add(Indices.of(draw.pipeline, indexCount));
        try (var pass = pass("Atlas diorama", raw.getTextureView())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Projection", projection);
            pass.setUniform("DynamicTransforms", transforms);
            for (int i = 0; i < draws.size(); i++) {
                var draw = draws.get(i);
                pipeline(pass, draw.pipeline);
                var textures = draw.textures;
                if (textures.texure0() != null) texture(pass, "Sampler0", textures.texure0(), textures.sampler0());
                if (textures.texure1() != null) texture(pass, "Sampler1", textures.texure1(), textures.sampler1());
                if (textures.texure2() != null) texture(pass, "Sampler2", textures.texure2(), textures.sampler2());
                drawMesh(pass, draw.buffer, indices.get(i), draw.indexCount);
            }
        } finally {
            // GPU-буферы закрываются отложенно, после кадра
            for (var draw : draws) draw.buffer.close();
        }
    }

    // элементы подряд с одним пайплайном и текстурами — одна отрисовка
    private static final class Batch {
        final RenderPipeline pipeline;
        final TextureSetup textures;
        final BufferBuilder builder;


        Batch(RenderPipeline pipeline, TextureSetup textures, BufferBuilder builder) {
            this.pipeline = pipeline;
            this.textures = textures;
            this.builder = builder;
        }

        void finish(List<Draw> draws) {
            var mesh = builder.build();
            if (mesh == null) return;
            try (mesh) {
                var indexCount = mesh.drawState().indexCount();
                var buffer = RenderSystem.getDevice().createBuffer(() -> "Atlas diorama vertices",
                        GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, mesh.vertexBuffer());
                draws.add(new Draw(pipeline, textures, buffer, indexCount));
            }
        }
    }

    private record Draw(RenderPipeline pipeline, TextureSetup textures, GpuBuffer buffer, int indexCount) {
    }

    // композиция на GUI-страницу: квад пайплайном PAGE_GUI, Mix/Amount — в цвете вершин
    private record PageState(TextureSetup textureSetup, Matrix3x2f pose, float x0, float y0, float x1, float y1,
                             float u0, float v0, float u1, float v1, int color,
                             @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements GuiElementRenderState {

        @Override
        public void buildVertices(VertexConsumer consumer) {
            consumer.addVertexWith2DPose(pose, x0, y0).setUv(u0, v0).setColor(color);
            consumer.addVertexWith2DPose(pose, x0, y1).setUv(u0, v1).setColor(color);
            consumer.addVertexWith2DPose(pose, x1, y1).setUv(u1, v1).setColor(color);
            consumer.addVertexWith2DPose(pose, x1, y0).setUv(u1, v0).setColor(color);
        }

        @Override
        public RenderPipeline pipeline() {
            return AtlasShaders.PAGE_GUI;
        }
    }

    // GuiGraphics в нашу GuiRenderState и без scissor: его Diorama считает по окну, а буфер не окно
    private static final class OffscreenGraphics extends GuiGraphics {
        OffscreenGraphics(GuiRenderState state) {
            super(Minecraft.getInstance(), state, -1, -1);
        }

        @Override
        public void enableScissor(int minX, int minY, int maxX, int maxY) {
        }

        @Override
        public void disableScissor() {
        }
    }

    // текстура буфера: AbstractTexture, чтобы RenderType книги в руке брал её из TextureManager по id;
    // при кроссфейде композиции меняются содержимым, id остаются
    private static final class InkTexture extends AbstractTexture {

        boolean exists() {
            return texture != null;
        }

        void create(String label, int width, int height) {
            close();
            var device = RenderSystem.getDevice();
            texture = createTexture("Atlas diorama " + label, width, height);
            textureView = device.createTextureView(texture);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }

        void swap(InkTexture other) {
            var texture = this.texture;
            var view = this.textureView;
            this.texture = other.texture;
            this.textureView = other.textureView;
            other.texture = texture;
            other.textureView = view;
        }
    }

    // --- различия GPU-API версий ---

    private static GpuTexture createTexture(String label, int width, int height) {
        //? if >=26.2 {
        /^return RenderSystem.getDevice().createTexture(label, TARGET_USAGE, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
        ^///?} else {
        return RenderSystem.getDevice().createTexture(label, TARGET_USAGE, TextureFormat.RGBA8, width, height, 1, 1);
        //?}
    }

    private static void clear(GpuTexture texture, float r, float g, float b, float a) {
        //? if >=26.2 {
        /^RenderSystem.getDevice().createCommandEncoder().clearColorTexture(texture, new Vector4f(r, g, b, a));
        ^///?} else {
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(texture,
                Math.round(a * 255) << 24 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255));
        //?}
    }

    private static RenderPass pass(String label, GpuTextureView target) {
        //? if >=26.2 {
        /^return RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> label, target, Optional.empty());
        ^///?} else {
        return RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> label, target, OptionalInt.empty());
        //?}
    }

    private static void pipeline(RenderPass pass, RenderPipeline pipeline) {
        //? if >=26.3 {
        /^pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        ^///?} else {
        pass.setPipeline(pipeline);
        //?}
    }

    private static void texture(RenderPass pass, String name, GpuTextureView view, @Nullable GpuSampler sampler) {
        //? if >=26.3 {
        /^pass.setUniform(name, view, sampler);
        ^///?} else {
        pass.bindTexture(name, view, sampler);
        //?}
    }

    private static void fullscreen(RenderPass pass) {
        //? if >=26.2 {
        /^pass.draw(3, 1, 0, 0);
        ^///?} else {
        pass.draw(0, 3);
        //?}
    }

    private static GpuBufferSlice transforms(Matrix4f modelView) {
        //? if >=26.2 {
        /^return RenderSystem.getDynamicUniforms().writeTransform(modelView);
        ^///?} else {
        return RenderSystem.getDynamicUniforms().writeTransform(modelView, new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f());
        //?}
    }

    private static BufferBuilder newBuilder(ByteBufferBuilder bytes, RenderPipeline pipeline) {
        //? if >=26.2 {
        /^return new BufferBuilder(bytes, pipeline.getPrimitiveTopology(), pipeline.getVertexFormatBinding(0));
        ^///?} else {
        return new BufferBuilder(bytes, pipeline.getVertexFormatMode(), pipeline.getVertexFormat());
        //?}
    }

    private static void drawMesh(RenderPass pass, GpuBuffer vertices, Indices indices, int indexCount) {
        //? if >=26.2 {
        /^pass.setVertexBuffer(0, vertices.slice());
        pass.setIndexBuffer(indices.buffer, indices.storage.type());
        pass.drawIndexed(indexCount, 1, 0, 0, 0);
        ^///?} else {
        pass.setVertexBuffer(0, vertices);
        pass.setIndexBuffer(indices.buffer, indices.storage.type());
        pass.drawIndexed(0, 0, indexCount, 1);
        //?}
    }

    // индексы квадов (и других примитивов) — общий буфер RenderSystem, берётся до прохода
    private record Indices(RenderSystem.AutoStorageIndexBuffer storage, GpuBuffer buffer) {
        static Indices of(RenderPipeline pipeline, int indexCount) {
            //? if >=26.2 {
            /^var storage = RenderSystem.getSequentialBuffer(pipeline.getPrimitiveTopology());
            ^///?} else {
            var storage = RenderSystem.getSequentialBuffer(pipeline.getVertexFormatMode());
            //?}
            return new Indices(storage, storage.getBuffer(indexCount));
        }
    }
}
*///?}
