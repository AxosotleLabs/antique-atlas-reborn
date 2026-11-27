package net.axolabs.antique_atlas_reborn.client;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.axolabs.antique_atlas_reborn.data.ITileStorage;
import net.axolabs.antique_atlas_reborn.texture.BiomeTileProviders;
import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.Util;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Обходит узлы сетки тайлов и для каждого отдаёт квартет сабтайлов с формой автотайла.
 * Окно соседей (текстуры уже разрешены) сдвигается по строке, поэтому каждый тайл
 * читается из хранилища и резолвится в текстуру один раз на строку:
 * <pre>
 *     a b
 *   c d e f
 *   g h i j
 *     k l
 * </pre>
 * a, b, c, k, l нужны только для проверки «одиночного объекта» — внешние соседи квартета.
 * Возвращаемый квартет переиспользуется между вызовами next().
 */
public class TileRenderIterator implements Iterator<SubTileQuartet>, Iterable<SubTileQuartet> {
    private ITileStorage tiles;
    private @Nullable Long2ObjectMap<TileTexture> overlay;
    private @Nullable Long2LongOpenHashMap reveal;
    private long now;
    private int step = 1;
    private final Rect scope = new Rect();

    private @Nullable TileTexture a, b, c, d, e, f, g, h, i, j, k, l;

    private final SubTile subD = new SubTile(SubTile.Part.BOTTOM_RIGHT);
    private final SubTile subE = new SubTile(SubTile.Part.BOTTOM_LEFT);
    private final SubTile subH = new SubTile(SubTile.Part.TOP_RIGHT);
    private final SubTile subI = new SubTile(SubTile.Part.TOP_LEFT);
    private final SubTileQuartet quartet = new SubTileQuartet(subD, subE, subH, subI);

    private int chunkX, chunkY;
    private int subtileX, subtileY;
    private boolean rowStart;


    public TileRenderIterator() {
    }

    public TileRenderIterator(ITileStorage tiles) {
        this.tiles = tiles;
        setScope(tiles.getScope());
    }

    /**
     * Переиспользование одного итератора между кадрами без аллокаций.
     */
    public TileRenderIterator reset(ITileStorage tiles, Rect scope, int step) {
        this.tiles = tiles;
        setStep(step);
        setScope(scope);
        return this;
    }

    public TileRenderIterator reset(ITileStorage tiles, int minX, int minY, int maxX, int maxY, int step) {
        this.tiles = tiles;
        if (step >= 1) this.step = step;
        setScope(minX, minY, maxX, maxY);
        return this;
    }

    /** Тайлы структур поверх местности; рисуются только в разведанных чанках. */
    public TileRenderIterator setOverlay(@Nullable Long2ObjectMap<TileTexture> overlay) {
        this.overlay = overlay;
        return this;
    }

    /** Время появления новых тайлов (TileReveal) — они проявляются плавно. */
    public TileRenderIterator setReveal(@Nullable Long2LongOpenHashMap reveal) {
        this.reveal = reveal;
        this.now = Util.getMillis();
        return this;
    }

    public void setStep(int step) {
        if (step >= 1) this.step = step;
        rewind();
    }

    public void setScope(int minX, int minY, int maxX, int maxY) {
        scope.set(minX, minY, maxX, maxY);
        rewind();
    }

    public void setScope(Rect scope) {
        setScope(scope.minX, scope.minY, scope.maxX, scope.maxY);
    }

    private void rewind() {
        chunkX = scope.minX;
        chunkY = scope.minY;
        subtileX = -1;
        subtileY = -1;
        rowStart = true;
    }

    @Override
    public Iterator<SubTileQuartet> iterator() {
        return this;
    }

    @Override
    public boolean hasNext() {
        return chunkX >= scope.minX && chunkX <= scope.maxX + 1
                && chunkY >= scope.minY && chunkY <= scope.maxY + 1;
    }

    @Override
    public SubTileQuartet next() {
        if (!hasNext()) throw new NoSuchElementException();
        if (rowStart) {
            a = b = c = d = e = null;
            f = texture(chunkX, chunkY - step);
            g = h = i = null;
            j = texture(chunkX, chunkY);
            k = l = null;
            rowStart = false;
        }

        a = b;
        b = texture(chunkX, chunkY - step * 2);
        c = d;
        d = e;
        e = f;
        f = texture(chunkX + step, chunkY - step);
        g = h;
        h = i;
        i = j;
        j = texture(chunkX + step, chunkY);
        k = l;
        l = texture(chunkX, chunkY + step);

        quartet.setCoords(subtileX, subtileY);
        // квартет: subD — низ-право тайла d, subE — низ-лево e, subH — верх-право h, subI — верх-лево i
        subD.texture = d;
        subE.texture = e;
        subH.texture = h;
        subI.texture = i;

        subD.shape = subE.shape = subH.shape = subI.shape = SubTile.Shape.CONVEX;
        applyAlpha();

        if (tilesToH(d, e)) stitchHorizontally(subD);
        if (tilesToH(e, d)) stitchHorizontally(subE);
        if (tilesToH(h, i)) stitchHorizontally(subH);
        if (tilesToH(i, h)) stitchHorizontally(subI);

        if (tilesToV(d, h)) {
            stitchVertically(subD);
            if (subD.shape == SubTile.Shape.CONCAVE && tilesTo(d, i)) subD.shape = SubTile.Shape.FULL;
        }
        if (tilesToV(h, d)) {
            stitchVertically(subH);
            if (subH.shape == SubTile.Shape.CONCAVE && tilesTo(h, e)) subH.shape = SubTile.Shape.FULL;
        }
        if (tilesToV(e, i)) {
            stitchVertically(subE);
            if (subE.shape == SubTile.Shape.CONCAVE && tilesTo(e, h)) subE.shape = SubTile.Shape.FULL;
        }
        if (tilesToV(i, e)) {
            stitchVertically(subI);
            if (subI.shape == SubTile.Shape.CONCAVE && tilesTo(i, d)) subI.shape = SubTile.Shape.FULL;
        }

        // одиночный объект — только если тайл не стыкуется и с внешними соседями
        if (subD.shape == SubTile.Shape.CONVEX && !tilesToV(d, a) && !tilesToH(d, c)) subD.shape = SubTile.Shape.SINGLE_OBJECT;
        if (subE.shape == SubTile.Shape.CONVEX && !tilesToV(e, b) && !tilesToH(e, f)) subE.shape = SubTile.Shape.SINGLE_OBJECT;
        if (subH.shape == SubTile.Shape.CONVEX && !tilesToH(h, g) && !tilesToV(h, k)) subH.shape = SubTile.Shape.SINGLE_OBJECT;
        if (subI.shape == SubTile.Shape.CONVEX && !tilesToH(i, j) && !tilesToV(i, l)) subI.shape = SubTile.Shape.SINGLE_OBJECT;

        chunkX += step;
        subtileX += 2;
        if (chunkX > scope.maxX + 1) {
            chunkX = scope.minX;
            subtileX = -1;
            chunkY += step;
            subtileY += 2;
            rowStart = true;
        }
        return quartet;
    }

    // вариация считается от (x + step, y + step) — как было раньше, чтобы рисунок карты не поменялся
    private @Nullable TileTexture texture(int x, int y) {
        var tile = tiles.getTile(x, y);
        if (tile == null) return null;
        if (overlay != null) {
            var structure = overlay.get(ChunkPos.asLong(x, y));
            if (structure != null) return structure;
        }
        return BiomeTileProviders.getInstance().getTextureFor(tile, x + step, y + step);
    }

    /**
     * Вершина сабтайла берёт минимум «присутствия» тайлов, которых касается: центр тайла — сам тайл,
     * середина ребра — два тайла, узел — все четыре. Так край к неразведанному плавно уходит в пергамент.
     */
    private void applyAlpha() {
        float pd = presence(d, chunkX - step, chunkY - step);
        float pe = presence(e, chunkX, chunkY - step);
        float ph = presence(h, chunkX - step, chunkY);
        float pi = presence(i, chunkX, chunkY);

        float node = Math.min(Math.min(pd, pe), Math.min(ph, pi));
        float top = Math.min(pd, pe);
        float bottom = Math.min(ph, pi);
        float left = Math.min(pd, ph);
        float right = Math.min(pe, pi);

        subD.setAlpha(pd, top, left, node);
        subE.setAlpha(top, pe, node, right);
        subH.setAlpha(left, node, ph, bottom);
        subI.setAlpha(node, right, bottom, pi);
    }

    private float presence(@Nullable TileTexture texture, int x, int y) {
        if (texture == null) return 0;
        return reveal == null ? 1 : TileReveal.progress(reveal, x, y, now);
    }

    private static void stitchHorizontally(SubTile st) {
        if (st.shape == SubTile.Shape.VERTICAL) st.shape = SubTile.Shape.CONCAVE;
        else if (st.shape == SubTile.Shape.CONVEX) st.shape = SubTile.Shape.HORIZONTAL;
    }

    private static void stitchVertically(SubTile st) {
        if (st.shape == SubTile.Shape.HORIZONTAL) st.shape = SubTile.Shape.CONCAVE;
        else if (st.shape == SubTile.Shape.CONVEX) st.shape = SubTile.Shape.VERTICAL;
    }

    private static boolean tilesTo(@Nullable TileTexture a, @Nullable TileTexture b) {
        return a != null && b != null && a.tiles(b);
    }

    private static boolean tilesToH(@Nullable TileTexture a, @Nullable TileTexture b) {
        return a != null && b != null && a.tilesHorizontally(b);
    }

    private static boolean tilesToV(@Nullable TileTexture a, @Nullable TileTexture b) {
        return a != null && b != null && a.tilesVertically(b);
    }
}
