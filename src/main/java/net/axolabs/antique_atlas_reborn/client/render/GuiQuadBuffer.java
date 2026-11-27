package net.axolabs.antique_atlas_reborn.client.render;

//? if >=1.21.6 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

// Квады GUI на 1.21.6+: вершины (уже в экранных координатах) копятся отрезками по текстуре в порядке добавления,
// в submit каждый отрезок уходит в GuiRenderState отдельным элементом с конвейером GUI_TEXTURED.
// Работает только с RenderType из AtlasRenderTypes (по ним известна текстура) и форматом позиция-цвет-UV.
public final class GuiQuadBuffer implements QuadBuffers {
    private final List<Segment> segments = new ArrayList<>();
    private final List<Segment> pool = new ArrayList<>();
    private final Recorder recorder = new Recorder();


    void begin() {
        pool.addAll(segments);
        segments.clear();
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        var texture = AtlasRenderTypes.textureOf(type);
        if (texture == null) throw new IllegalArgumentException("GUI quads need AtlasRenderTypes.text: " + type);
        var last = segments.isEmpty() ? null : segments.getLast();
        if (last == null || !last.texture.equals(texture)) {
            last = pool.isEmpty() ? new Segment() : pool.removeLast();
            last.reset(texture);
            segments.add(last);
        }
        recorder.target = last;
        return recorder;
    }

    void submit(GuiGraphics graphics) {
        //? if neoforge {
        var scissor = graphics.peekScissorStack();
        //?} else {
        /^var scissor = graphics.scissorStack.peek();
        ^///?}
        var textures = Minecraft.getInstance().getTextureManager();
        for (var segment : segments) {
            if (segment.vertexCount() < 4) continue;
            var texture = textures.getTexture(segment.texture);
            var state = new QuadsState(TextureSetup.singleTexture(texture.getTextureView(), texture.getSampler()),
                    segment.positions.toFloatArray(), segment.uvs.toFloatArray(), segment.colors.toIntArray(),
                    scissor, segment.bounds(scissor));
            //? if neoforge {
            graphics.submitGuiElementRenderState(state);
            //?} else {
            /^graphics.guiRenderState.submitGuiElement(state);
            ^///?}
        }
        begin();
    }

    private static final class Segment {
        ResourceLocation texture;
        final FloatArrayList positions = new FloatArrayList();
        final FloatArrayList uvs = new FloatArrayList();
        final IntArrayList colors = new IntArrayList();
        float minX, minY, maxX, maxY;


        void reset(ResourceLocation texture) {
            this.texture = texture;
            positions.clear();
            uvs.clear();
            colors.clear();
            minX = minY = Float.MAX_VALUE;
            maxX = maxY = -Float.MAX_VALUE;
        }

        int vertexCount() {
            return colors.size();
        }

        ScreenRectangle bounds(ScreenRectangle scissor) {
            int x0 = (int) Math.floor(minX), y0 = (int) Math.floor(minY);
            var rect = new ScreenRectangle(x0, y0, (int) Math.ceil(maxX) - x0, (int) Math.ceil(maxY) - y0);
            return scissor != null ? scissor.intersection(rect) : rect;
        }
    }

    // одна вершина за раз: позиция, затем цвет и UV в любом порядке; свет и нормаль GUI не нужны
    private static final class Recorder implements VertexConsumer {
        Segment target;


        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            target.positions.add(x);
            target.positions.add(y);
            target.uvs.add(0);
            target.uvs.add(0);
            target.colors.add(0xFFFFFFFF);
            target.minX = Math.min(target.minX, x);
            target.minY = Math.min(target.minY, y);
            target.maxX = Math.max(target.maxX, x);
            target.maxY = Math.max(target.maxY, y);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }

        @Override
        public VertexConsumer setColor(int argb) {
            target.colors.set(target.colors.size() - 1, argb);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int i = target.uvs.size() - 2;
            target.uvs.set(i, u);
            target.uvs.set(i + 1, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }

        //? if >=26.3 {
        /^@Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }
        ^///?}
    }

    private record QuadsState(TextureSetup textureSetup, float[] positions, float[] uvs, int[] colors,
                              ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (int i = 0; i < colors.length; i++) {
                consumer.addVertex(positions[i * 2], positions[i * 2 + 1], 0).setUv(uvs[i * 2], uvs[i * 2 + 1]).setColor(colors[i]);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI_TEXTURED;
        }
    }
}
*///?}
