package net.axolabs.antique_atlas_reborn.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.axolabs.antique_atlas_reborn.client.diorama.DioramaInkRenderer;
import net.axolabs.antique_atlas_reborn.client.render.AtlasRenderTypes;
import net.axolabs.antique_atlas_reborn.client.render.PoseUtil;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.axolabs.antique_atlas_reborn.client.texture.ATexture;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.axolabs.antique_atlas_reborn.gui.GuiAtlas;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.marker.DimensionMarkersData;
import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.structure.client.StructureClientStorage;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Миникарта на развороте атласа в руке (от первого лица). Сторона — как у атласа ({@link AtlasTurn}), в пещерах — север.
 * Всё рисуется через QuadBuffers и RenderType.text: блендинг и тонировка
 * задаются render type'ом и цветом вершин, RenderSystem тут не трогаем.
 */
public class OverlayRenderer {
    private static final int CHUNK_SIZE = 16;
    private static final float INNER_SCALE = 1.9F;
    private static final float BOOK_SCALE = 1.5F;
    private static final int BOOK_WIDTH = (int) (310 * BOOK_SCALE);
    private static final int BOOK_HEIGHT = (int) (218 * BOOK_SCALE);
    // полностью прозрачное окно book_frame.png (у рамки своя полупрозрачная кромка снаружи него)
    // и затухание у его краёв: в текселях книги, переведённые в единицы тайлов
    private static final float MAP_LEFT = 22 * BOOK_SCALE / INNER_SCALE;
    private static final float MAP_TOP = 17 * BOOK_SCALE / INNER_SCALE;
    private static final float MAP_RIGHT = 287 * BOOK_SCALE / INNER_SCALE;
    private static final float MAP_BOTTOM = 199 * BOOK_SCALE / INNER_SCALE;
    private static final float MAP_EDGE_FADE = 18 * BOOK_SCALE / INNER_SCALE;
    // роза ветров в правом верхнем углу окна, как в GuiAtlas
    private static final int COMPASS_ROSE_SIZE = 28;
    private static final int COMPASS_ROSE_X = (int) (286 * BOOK_SCALE) - COMPASS_ROSE_SIZE;
    private static final int COMPASS_ROSE_Y = (int) (18 * BOOK_SCALE);
    private static final int VIEW_WIDTH = 310;
    private static final int VIEW_HEIGHT = 218;
    private static final int SHAPE_MIDDLE_X = (int) (BOOK_WIDTH / (INNER_SCALE * 2));
    private static final int SHAPE_MIDDLE_Y = (int) (BOOK_HEIGHT / (INNER_SCALE * 2));
    private static final int MARKER_SIZE = 32;
    private static final int MARKER_HALF = MARKER_SIZE / 16;
    private static final int MARKER_DRAW_SIZE = MARKER_SIZE / 2;
    private static final int MARKER_OFFSET = 4 - MARKER_SIZE / 4;
    private static final int MARKER_PIXELS_PER_CHUNK = 8;
    private static final float STRUCTURE_MARKER_SCALE = 0.5F;
    // иконка волшебной карты 8x8 → 12 px, чуть мельче 16-пиксельных меток структур
    private static final float MAGIC_MARKER_SIZE = 12;
    private static final float MAGIC_MARKER_HALF = MAGIC_MARKER_SIZE / 2;

    // с Diorama не дальше «4c», как атлас и миникарта: 4 единицы тайла на чанк = 0.25 на блок
    private static final int DIORAMA_MIN_TILE_SIZE = 4;
    private static final long DIORAMA_BLEND_MS = 300;
    // свои буферы диорамы для книги в руке (видна вместе с HUD-миникартой) — в пропорциях книги
    private static final int DIORAMA_WIDTH = 640;
    private static final int DIORAMA_HEIGHT = Math.round(DIORAMA_WIDTH * (float) BOOK_HEIGHT / BOOK_WIDTH);

    private final TileBatch tileBatch = new TileBatch();
    private final DioramaInkRenderer diorama = new DioramaInkRenderer(DIORAMA_WIDTH, DIORAMA_HEIGHT);
    /** Доля диорамы, 0 — плоские тайлы; плавно идёт к цели за DIORAMA_BLEND_MS. */
    private float dioramaBlend;
    private long lastBlendFrame;
    private final Rect chunkScope = new Rect();
    private final Rect bucketScope = new Rect();
    private @Nullable TileRenderIterator tiles;
    /** Сторона диорамы в этом кадре (в пещерах — 0). */
    private int turns;


    public void drawOverlay(PoseStack pose, QuadBuffers buffer, int light, ItemStack atlas) {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof GuiAtlas) return;
        if (mc.level == null || mc.player == null) return;
        if (!atlas.is(ItemRegistries.ATLAS.get())) return;

        drawMinimap(pose, buffer, light, mc.level, mc.player, AtlasItem.getAtlasID(atlas), AtlasItem.isMagic(atlas));
    }

    private void drawMinimap(PoseStack pose, QuadBuffers buffer, int light, ClientLevel level, LocalPlayer player, int atlasId, boolean magic) {
        var tileSize = AtlasConfig.TILE_SIZE.get();
        if (DioramaUtil.isActive()) tileSize = Math.max(tileSize, DIORAMA_MIN_TILE_SIZE);
        var chunkX = player.getX() / CHUNK_SIZE;
        var chunkZ = player.getZ() / CHUNK_SIZE;
        var layer = CaveView.layerFor(level, player);
        turns = layer == level.dimension() ? AtlasTurn.get() : 0;
        updateChunkScope(chunkX, chunkZ, tileSize);

        pose.pushPose();
        pose.translate(0, 0, 0.01);
        Textures.BOOK.drawWithLight(buffer, pose, 0, 0, BOOK_WIDTH, BOOK_HEIGHT, light);
        pose.popPose();

        // под землёй — слой пещер: у него нет структур, метки берутся из реального измерения
        var atlasData = AtlasStorage.TILES.getData(atlasId, level);
        var worldData = atlasData.getWorldData(layer);
        var markerData = layer == level.dimension() ? worldData : atlasData.getWorldData(level.dimension());

        pose.pushPose();
        pose.scale(INNER_SCALE, INNER_SCALE, 1F);
        if (tiles == null) tiles = new TileRenderIterator(worldData);
        tiles.setOverlay(StructureClientStorage.getTiles(layer)).setReveal(TileReveal.get(layer));
        var blend = prepareDiorama(level, player, layer, worldData, tileSize);
        if (blend < 1) drawTiles(pose, buffer, light, worldData, chunkX, chunkZ, tileSize, 1 - blend);
        if (blend > 0) drawDiorama(pose, buffer, blend);
        pose.translate(0, 0, -0.01);
        drawMarkers(pose, buffer, light, level, layer, markerData, atlasId, chunkX, chunkZ, magic);
        pose.popPose();

        pose.translate(0, 0, -0.015);
        drawCompassRose(pose, buffer, light);

        pose.translate(0, 0, -0.005);
        drawPlayer(pose, buffer, light, player);

        // рамка поверх, чтобы края карты были ровными
        pose.translate(0, 0, -0.01);
        Textures.BOOK_FRAME.drawWithLight(buffer, pose, 0, 0, BOOK_WIDTH, BOOK_HEIGHT, light);
    }

    /**
     * Диорама страницы в своих буферах: центр — игрок, масштаб — как у тайлов; под землёй — плоские тайлы пещер.
     * Центр прижат к пикселям буфера: перерисовка — только при сдвиге на пиксель, смене данных или зума.
     */
    private float prepareDiorama(ClientLevel level, LocalPlayer player, ResourceKey<Level> layer, WorldData worldData, int tileSize) {
        var available = false;
        if (DioramaUtil.isActive() && layer == level.dimension()) {
            int width = diorama.guiWidth(), height = diorama.guiHeight();
            // GUI-пикселей буфера на единицу тайла и на блок
            var unit = width / (BOOK_WIDTH / INNER_SCALE);
            var scale = unit * tileSize / CHUNK_SIZE;
            int cx = Math.round(SHAPE_MIDDLE_X * unit), cy = Math.round(SHAPE_MIDDLE_Y * unit);
            var originX = SHAPE_MIDDLE_X - cx / unit;
            var originY = SHAPE_MIDDLE_Y - cy / unit;
            var pixels = scale * DioramaInkRenderer.pixelsPerGuiPixel();
            available = diorama.area(0, 0, width, height, cx, cy)
                    .fade((MAP_LEFT - originX) * unit, (MAP_TOP - originY) * unit,
                            (MAP_RIGHT - originX) * unit, (MAP_BOTTOM - originY) * unit, MAP_EDGE_FADE * unit)
                    .circle(0, 0, 0, 1)
                    .view(Math.round(player.getX() * pixels) / pixels, Math.round(player.getZ() * pixels) / pixels,
                            scale, level.getSeaLevel())
                    .layer(DioramaUtil.SURFACE)
                    .turns(turns)
                    .prepare(null, level.dimension(), layer, worldData);
        }
        var now = Util.getMillis();
        var step = lastBlendFrame == 0 ? 0 : Math.min(now - lastBlendFrame, DIORAMA_BLEND_MS) / (float) DIORAMA_BLEND_MS;
        lastBlendFrame = now;
        dioramaBlend = Mth.clamp(dioramaBlend + (available ? step : -step), 0, 1);
        if (!diorama.hasImage()) dioramaBlend = 0;
        return dioramaBlend;
    }

    /** Композиция диорамы квадом на страницу (в единицах тайла), умножением на освещённую бумагу. */
    private void drawDiorama(PoseStack pose, QuadBuffers buffer, float amount) {
        var unit = diorama.guiWidth() / (BOOK_WIDTH / INNER_SCALE);
        float cx = Math.round(SHAPE_MIDDLE_X * unit), cy = Math.round(SHAPE_MIDDLE_Y * unit);
        float x0 = SHAPE_MIDDLE_X - cx / unit, y0 = SHAPE_MIDDLE_Y - cy / unit;
        diorama.drawPage(pose, buffer, x0, y0, x0 + diorama.guiWidth() / unit, y0 + diorama.guiHeight() / unit, amount);
    }

    private void drawTiles(PoseStack pose, QuadBuffers buffer, int light, WorldData worldData, double chunkX, double chunkZ,
                           int tileSize, float alpha) {
        if (tiles == null) tiles = new TileRenderIterator(worldData);
        tiles.reset(worldData, chunkScope, 1);
        var tileHalfSize = tileSize / 2;
        // у рамки тайлы растворяются в пергамент, как край неразведанного; тайлы кладутся без поворота,
        // поэтому и окно затухания — повёрнутое обратно вокруг середины
        double l = MAP_LEFT - SHAPE_MIDDLE_X, t = MAP_TOP - SHAPE_MIDDLE_Y, r = MAP_RIGHT - SHAPE_MIDDLE_X, b = MAP_BOTTOM - SHAPE_MIDDLE_Y;
        double x0 = AtlasTurn.x(turns, l, t), z0 = AtlasTurn.z(turns, l, t), x1 = AtlasTurn.x(turns, r, b), z1 = AtlasTurn.z(turns, r, b);
        tileBatch.fade((float) (SHAPE_MIDDLE_X + Math.min(x0, x1)), (float) (SHAPE_MIDDLE_Y + Math.min(z0, z1)),
                (float) (SHAPE_MIDDLE_X + Math.max(x0, x1)), (float) (SHAPE_MIDDLE_Y + Math.max(z0, z1)), MAP_EDGE_FADE).alpha(alpha);

        var originX = chunkScope.minX - chunkX;
        var originZ = chunkScope.minY - chunkZ;
        while (tiles.hasNext()) {
            var quartet = tiles.next();
            for (int k = 0; k < quartet.size(); k++) {
                var subtile = quartet.get(k);
                if (subtile.texture == null || subtile.isInvisible()) continue;
                // позиция сабтайла относительно игрока, в чанках
                var relX = subtile.x / 2.0 + originX;
                var relZ = subtile.y / 2.0 + originZ;
                tileBatch.addSubTile(subtile,
                        SHAPE_MIDDLE_X + Mth.floor(relX * tileSize),
                        SHAPE_MIDDLE_Y + Mth.floor(relZ * tileSize),
                        tileHalfSize);
            }
        }
        pose.pushPose();
        if (turns != 0) {
            pose.translate(SHAPE_MIDDLE_X, SHAPE_MIDDLE_Y, 0);
            PoseUtil.rotate(pose, Axis.ZP, AtlasTurn.degrees(turns));
            pose.translate(-SHAPE_MIDDLE_X, -SHAPE_MIDDLE_Y, 0);
        }
        tileBatch.draw(buffer, pose.last(), light);
        pose.popPose();
    }

    private void drawMarkers(PoseStack pose, QuadBuffers buffer, int light, ClientLevel level, ResourceKey<Level> layer,
                             WorldData worldData, int atlasId, double chunkX, double chunkZ, boolean magic) {
        bucketScope.set(
                DimensionMarkersData.toBucket(chunkScope.minX),
                DimensionMarkersData.toBucket(chunkScope.minY),
                DimensionMarkersData.toBucket(chunkScope.maxX),
                DimensionMarkersData.toBucket(chunkScope.maxY));

        drawStructureMarkers(pose, buffer, light, layer, worldData, chunkX, chunkZ, magic);
        if (magic) drawMagicMarkers(pose, buffer, light, layer, worldData, chunkX, chunkZ);

        var global = AtlasStorage.GLOBAL_MARKERS.getClientData();
        if (global != null) drawMarkersData(pose, buffer, light, global.getMarkersDataInWorld(level.dimension()), worldData, chunkX, chunkZ);

        var local = AtlasStorage.MARKERS.getClientMarkersData(atlasId);
        if (local != null) drawMarkersData(pose, buffer, light, local.getMarkersDataInWorld(level.dimension()), worldData, chunkX, chunkZ);
    }

    private void drawStructureMarkers(PoseStack pose, QuadBuffers buffer, int light, ResourceKey<Level> layer, WorldData worldData,
                                      double chunkX, double chunkZ, boolean magic) {
        for (var marker : StructureClientStorage.getMarkers(layer, magic)) {
            if (marker.chunkX() < chunkScope.minX || marker.chunkX() > chunkScope.maxX
                    || marker.chunkZ() < chunkScope.minY || marker.chunkZ() > chunkScope.maxY) continue;
            var x = pageX(marker.chunkX() + 0.5 - chunkX, marker.chunkZ() + 0.5 - chunkZ);
            var y = pageY(marker.chunkX() + 0.5 - chunkX, marker.chunkZ() + 0.5 - chunkZ);
            if (x + MARKER_HALF > 240 || x - MARKER_HALF < 3 || y + MARKER_HALF >= 166 || y - MARKER_HALF < 0) continue;
            if (!marker.texture().isVisible(1) || !marker.isDiscovered(worldData)) continue;
            marker.texture().drawWithLight(buffer, pose, x, y, STRUCTURE_MARKER_SCALE, light);
        }
    }

    /** Метки волшебного атласа: по разведанному чанку старта. В слое пещер список пуст. */
    private void drawMagicMarkers(PoseStack pose, QuadBuffers buffer, int light, ResourceKey<Level> layer, WorldData worldData,
                                  double chunkX, double chunkZ) {
        var markers = StructureClientStorage.getMagicMarkers(layer);
        for (int i = 0, n = markers.size(); i < n; i++) {
            var marker = markers.get(i);
            if (marker.chunkX() < chunkScope.minX || marker.chunkX() > chunkScope.maxX
                    || marker.chunkZ() < chunkScope.minY || marker.chunkZ() > chunkScope.maxY) continue;
            var x = pageX(marker.chunkX() + 0.5 - chunkX, marker.chunkZ() + 0.5 - chunkZ);
            var y = pageY(marker.chunkX() + 0.5 - chunkX, marker.chunkZ() + 0.5 - chunkZ);
            if (x + MARKER_HALF > 240 || x - MARKER_HALF < 3 || y + MARKER_HALF >= 166 || y - MARKER_HALF < 0) continue;
            if (!marker.isVisible(worldData)) continue;
            ATexture.quad(buffer.getBuffer(AtlasRenderTypes.text(marker.icon())), pose.last(),
                    x - MAGIC_MARKER_HALF, y - MAGIC_MARKER_HALF, x + MAGIC_MARKER_HALF, y + MAGIC_MARKER_HALF,
                    0, 0, 1, 1, ATexture.WHITE, light);
        }
    }

    private void drawMarkersData(PoseStack pose, QuadBuffers buffer, int light, @Nullable DimensionMarkersData markersData,
                                 WorldData worldData, double chunkX, double chunkZ) {
        if (markersData == null) return;
        for (int bx = bucketScope.minX; bx <= bucketScope.maxX; bx++) {
            for (int bz = bucketScope.minY; bz <= bucketScope.maxY; bz++) {
                var markers = markersData.getMarkersAtChunk(bx, bz);
                if (markers == null) continue;
                for (var marker : markers) {
                    var x = pageX(marker.getChunkX() - chunkX, marker.getChunkZ() - chunkZ);
                    var y = pageY(marker.getChunkX() - chunkX, marker.getChunkZ() - chunkZ);
                    renderMarker(pose, buffer, light, marker, x, y, worldData);
                }
            }
        }
    }

    private void renderMarker(PoseStack pose, QuadBuffers buffer, int light, Marker marker, int x, int y, WorldData worldData) {
        if (x + MARKER_HALF > 240 || x - MARKER_HALF < 3 || y + MARKER_HALF >= 166 || y - MARKER_HALF < 0) return;
        if (!marker.isVisibleAhead() && !worldData.hasTileAt(marker.getChunkX(), marker.getChunkZ())) return;

        var type = marker.getMarkerType();
        var drawX = x + MARKER_OFFSET;
        var drawY = y + MARKER_OFFSET;
        type.getTexture().drawWithLight(buffer, pose, drawX, drawY, MARKER_DRAW_SIZE, MARKER_DRAW_SIZE, light, ATexture.WHITE);
        type.getTextureAccent().drawWithLight(buffer, pose, drawX, drawY, MARKER_DRAW_SIZE, MARKER_DRAW_SIZE, light, ColorUtil.opaque(marker.getColor()));
    }

    private void drawPlayer(PoseStack pose, QuadBuffers buffer, int light, LocalPlayer player) {
        var width = AtlasConfig.PLAYER_ICON_WIDTH.get();
        var height = AtlasConfig.PLAYER_ICON_HEIGHT.get();
        pose.pushPose();
        pose.translate(BOOK_WIDTH / 2, BOOK_HEIGHT / 2, 0);
        PoseUtil.rotate(pose, Axis.ZP, player.getYHeadRot() + 180 + AtlasTurn.degrees(turns));
        pose.translate(-width / 2.0, -height / 2.0, 0);
        Textures.PLAYER.drawWithLight(buffer, pose, 0, 0, width, height, light);
        pose.popPose();
    }

    /** Роза ветров в правом верхнем углу окна, повёрнута вместе с картой. */
    private void drawCompassRose(PoseStack pose, QuadBuffers buffer, int light) {
        pose.pushPose();
        if (turns != 0) {
            var half = COMPASS_ROSE_SIZE / 2f;
            pose.translate(COMPASS_ROSE_X + half, COMPASS_ROSE_Y + half, 0);
            PoseUtil.rotate(pose, Axis.ZP, AtlasTurn.degrees(turns));
            pose.translate(-COMPASS_ROSE_X - half, -COMPASS_ROSE_Y - half, 0);
        }
        Textures.COMPASS_ROSE.drawWithLight(buffer, pose, COMPASS_ROSE_X, COMPASS_ROSE_Y, COMPASS_ROSE_SIZE, COMPASS_ROSE_SIZE, light);
        pose.popPose();
    }

    /** Смещение метки от игрока в чанках — в пиксели страницы с учётом стороны. */
    private int pageX(double dx, double dz) {
        return SHAPE_MIDDLE_X + Mth.floor(AtlasTurn.u(turns, dx, dz) * MARKER_PIXELS_PER_CHUNK);
    }

    private int pageY(double dx, double dz) {
        return SHAPE_MIDDLE_Y + Mth.floor(AtlasTurn.w(turns, dx, dz) * MARKER_PIXELS_PER_CHUNK);
    }

    private void updateChunkScope(double chunkX, double chunkZ, int tileSize) {
        // повёрнутая на четверть страница по миру шире по Z и уже по X
        var halfW = (turns % 2 == 0 ? VIEW_WIDTH : VIEW_HEIGHT) / (4f * tileSize);
        var halfH = (turns % 2 == 0 ? VIEW_HEIGHT : VIEW_WIDTH) / (4f * tileSize);
        if (turns != 0) {
            // запас под северный край несимметричен — у повёрнутой страницы берём с обеих сторон больший
            chunkScope.set(Mth.floor(chunkX - halfW) - 4, Mth.floor(chunkZ - halfH) - 4,
                    Mth.ceil(chunkX + halfW) + 4, Mth.ceil(chunkZ + halfH) + 4);
            return;
        }
        chunkScope.set(
                Mth.floor(chunkX - halfW) - 4,
                Mth.floor(chunkZ - halfH) - 3,
                Mth.ceil(chunkX + halfW) + 4,
                Mth.ceil(chunkZ + halfH) + 2);
    }
}
