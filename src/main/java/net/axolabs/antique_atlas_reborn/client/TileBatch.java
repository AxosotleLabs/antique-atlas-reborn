package net.axolabs.antique_atlas_reborn.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.axolabs.antique_atlas_reborn.client.texture.ATexture;
import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

import java.util.ArrayList;

/**
 * Копит квады сабтайлов и рисует их пачками по текстуре: смена RenderType в BufferSource
 * сбрасывает предыдущий батч, поэтому группировка экономит draw call'ы. У каждого угла своя альфа.
 * <p>
 * Край области карты растворяется в пергамент так же, как край неразведанного: альфа вершин
 * умножается на smoothstep от расстояния до края. Сабтайлы в полосе затухания режутся по сетке
 * опорных точек этой полосы, поэтому переход гладкий, а за край не вылезает ни пикселя.
 * Буферы переиспользуются между кадрами, в кадре ничего не аллоцируется.
 */
public final class TileBatch {
    public static final float TILE_U = 1f / 4f;
    public static final float TILE_V = 1f / 6f;

    private static final int MAX_CACHED_TEXTURES = 512;
    private static final int FLOATS_PER_QUAD = 8;
    // опорных точек на полосу затухания: чем больше, тем точнее кривая
    private static final int FADE_STEPS = 6;
    private static final int MAX_POINTS = (FADE_STEPS + 1) * 2 + 2;

    private final Reference2ObjectOpenHashMap<TileTexture, Batch> batches = new Reference2ObjectOpenHashMap<>();
    private final ArrayList<Batch> used = new ArrayList<>();

    // затухание у края области карты; fade <= 0 — без него
    private float left, top, right, bottom, fade;
    private float alpha = 1;
    private final float[] xs = new float[MAX_POINTS], ys = new float[MAX_POINTS];
    private final float[] maskX = new float[MAX_POINTS], maskY = new float[MAX_POINTS];


    /** Прямоугольник карты и ширина затухания у его краёв, в координатах квадов. */
    public TileBatch fade(float left, float top, float right, float bottom, float fade) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.fade = fade;
        return this;
    }

    /** Общая прозрачность всех квадов (например, прозрачность миникарты). */
    public TileBatch alpha(float alpha) {
        this.alpha = alpha;
        return this;
    }

    /** Сабтайл в квадрате (x, y, size) с альфой проявления, умноженной на затухание у края. */
    public void addSubTile(SubTile subtile, float x, float y, float size) {
        var texture = subtile.texture;
        if (texture == null) return;
        float x1 = x + size, y1 = y + size;
        float u0 = subtile.getTextureU() * TILE_U, v0 = subtile.getTextureV() * TILE_V;
        float tl = subtile.alphaTopLeft, tr = subtile.alphaTopRight, bl = subtile.alphaBottomLeft, br = subtile.alphaBottomRight;

        if (fade <= 0 || x >= left + fade && x1 <= right - fade && y >= top + fade && y1 <= bottom - fade) {
            add(texture, x, y, x1, y1, u0, v0, u0 + TILE_U, v0 + TILE_V, tl, tr, bl, br);
            return;
        }
        if (x1 <= left || x >= right || y1 <= top || y >= bottom) return;

        // маска раскладывается по осям, поэтому режем только по опорным точкам полос затухания
        int nx = points(xs, maskX, x, x1, left, right);
        int ny = points(ys, maskY, y, y1, top, bottom);
        for (int j = 0; j + 1 < ny; j++) {
            float py0 = ys[j], py1 = ys[j + 1];
            if (maskY[j] <= 0 && maskY[j + 1] <= 0) continue;
            float fy0 = (py0 - y) / size, fy1 = (py1 - y) / size;
            float qv0 = v0 + fy0 * TILE_V, qv1 = v0 + fy1 * TILE_V;
            for (int i = 0; i + 1 < nx; i++) {
                float px0 = xs[i], px1 = xs[i + 1];
                if (maskX[i] <= 0 && maskX[i + 1] <= 0) continue;
                float fx0 = (px0 - x) / size, fx1 = (px1 - x) / size;
                add(texture, px0, py0, px1, py1,
                        u0 + fx0 * TILE_U, qv0, u0 + fx1 * TILE_U, qv1,
                        bilinear(tl, tr, bl, br, fx0, fy0) * maskX[i] * maskY[j],
                        bilinear(tl, tr, bl, br, fx1, fy0) * maskX[i + 1] * maskY[j],
                        bilinear(tl, tr, bl, br, fx0, fy1) * maskX[i] * maskY[j + 1],
                        bilinear(tl, tr, bl, br, fx1, fy1) * maskX[i + 1] * maskY[j + 1]);
            }
        }
    }

    /** Квад по осям с альфой углов TL, TR, BL, BR (0..1, умножается на общую прозрачность). */
    public void add(TileTexture texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1,
                    float tl, float tr, float bl, float br) {
        var batch = batches.get(texture);
        if (batch == null) {
            batch = new Batch(texture.renderType());
            batches.put(texture, batch);
        }
        if (batch.colors.isEmpty()) used.add(batch);
        var v = batch.vertices;
        v.add(x0); v.add(y0); v.add(x1); v.add(y1);
        v.add(u0); v.add(v0); v.add(u1); v.add(v1);
        var c = batch.colors;
        c.add(white(tl * alpha));
        c.add(white(tr * alpha));
        c.add(white(bl * alpha));
        c.add(white(br * alpha));
    }

    public void draw(QuadBuffers buffer, PoseStack.Pose pose, int light) {
        for (int b = 0; b < used.size(); b++) {
            var batch = used.get(b);
            var consumer = buffer.getBuffer(batch.type);
            var v = batch.vertices.elements();
            var c = batch.colors.elements();
            for (int q = 0, n = batch.colors.size() / 4; q < n; q++) {
                int f = q * FLOATS_PER_QUAD, k = q * 4;
                ATexture.quad(consumer, pose, v[f], v[f + 1], v[f + 2], v[f + 3], v[f + 4], v[f + 5], v[f + 6], v[f + 7],
                        c[k], c[k + 1], c[k + 2], c[k + 3], light);
            }
            batch.vertices.clear();
            batch.colors.clear();
        }
        used.clear();
        fade = 0;
        alpha = 1;
        // после перезагрузки ресурсов старые TileTexture больше не встретятся
        if (batches.size() > MAX_CACHED_TEXTURES) batches.clear();
    }

    /** Точки разреза отрезка [a, b]: его концы и опорные точки обеих полос затухания внутри; возвращает их число. */
    private int points(float[] out, float[] mask, float a, float b, float min, float max) {
        int n = 0;
        out[n++] = a;
        var step = fade / FADE_STEPS;
        for (int k = 0; k <= FADE_STEPS; k++) {
            var p = min + k * step;
            if (p > a && p < b) out[n++] = p;
        }
        for (int k = 0; k <= FADE_STEPS; k++) {
            var p = max - fade + k * step;
            // полосы могут перекрыться на очень узкой карте — точки должны идти по возрастанию
            if (p > a && p < b && p > out[n - 1]) out[n++] = p;
        }
        out[n++] = b;
        for (int i = 0; i < n; i++) mask[i] = edge(out[i] - min) * edge(max - out[i]);
        return n;
    }

    private float edge(float distance) {
        var t = Mth.clamp(distance / fade, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float bilinear(float tl, float tr, float bl, float br, float fx, float fy) {
        var top = tl + (tr - tl) * fx;
        var bottom = bl + (br - bl) * fx;
        return top + (bottom - top) * fy;
    }

    private static int white(float alpha) {
        return Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | 0xFFFFFF;
    }

    private static final class Batch {
        final RenderType type;
        final FloatArrayList vertices = new FloatArrayList();
        final IntArrayList colors = new IntArrayList();


        Batch(RenderType type) {
            this.type = type;
        }
    }
}
