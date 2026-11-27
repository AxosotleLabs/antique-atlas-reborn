package net.axolabs.antique_atlas_reborn.client.render;

//? if >=26.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.List;

// Квады в мире на 26.2+: общего буфера кадра (MultiBufferSource) больше нет. Вершины (уже в координатах позы)
// копятся отрезками по RenderType, submit отдаёт каждый отрезок в SubmitNodeCollector как своя геометрия.
public final class WorldQuadBuffer implements QuadBuffers {
    private final List<Segment> segments = new ArrayList<>();
    private final List<Segment> pool = new ArrayList<>();
    private final Recorder recorder = new Recorder();


    @Override
    public VertexConsumer getBuffer(RenderType type) {
        var last = segments.isEmpty() ? null : segments.getLast();
        if (last == null || last.type != type) {
            last = pool.isEmpty() ? new Segment() : pool.removeLast();
            last.reset(type);
            segments.add(last);
        }
        recorder.target = last;
        return recorder;
    }

    public void submit(SubmitNodeCollector collector) {
        for (var segment : segments) {
            if (segment.colors.size() < 4) continue;
            var positions = segment.positions.toFloatArray();
            var uvs = segment.uvs.toFloatArray();
            var colors = segment.colors.toIntArray();
            var lights = segment.lights.toIntArray();
            collector.submitCustomGeometry(new PoseStack(), segment.type, (pose, consumer) -> {
                for (int i = 0; i < colors.length; i++) {
                    consumer.addVertex(positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2])
                            .setColor(colors[i]).setUv(uvs[i * 2], uvs[i * 2 + 1]).setLight(lights[i]);
                }
            });
        }
        pool.addAll(segments);
        segments.clear();
    }

    private static final class Segment {
        RenderType type;
        final FloatArrayList positions = new FloatArrayList();
        final FloatArrayList uvs = new FloatArrayList();
        final IntArrayList colors = new IntArrayList();
        final IntArrayList lights = new IntArrayList();


        void reset(RenderType type) {
            this.type = type;
            positions.clear();
            uvs.clear();
            colors.clear();
            lights.clear();
        }
    }

    private static final class Recorder implements VertexConsumer {
        Segment target;


        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            target.positions.add(x);
            target.positions.add(y);
            target.positions.add(z);
            target.uvs.add(0);
            target.uvs.add(0);
            target.colors.add(0xFFFFFFFF);
            target.lights.add(0xF000F0);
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
            target.lights.set(target.lights.size() - 1, u | v << 16);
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
}
*///?}
