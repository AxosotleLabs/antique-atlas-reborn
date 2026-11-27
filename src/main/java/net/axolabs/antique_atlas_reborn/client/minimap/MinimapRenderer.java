package net.axolabs.antique_atlas_reborn.client.minimap;

import net.axolabs.antique_atlas_reborn.client.render.VertexUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import com.mojang.math.Axis;
import net.axolabs.antique_atlas_reborn.client.AtlasTurn;
import net.axolabs.antique_atlas_reborn.client.CaveView;
import net.axolabs.antique_atlas_reborn.client.SubTile;
import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.TileBatch;
import net.axolabs.antique_atlas_reborn.client.TileRenderIterator;
import net.axolabs.antique_atlas_reborn.client.TileReveal;
import net.axolabs.antique_atlas_reborn.client.diorama.DioramaInkRenderer;
import net.axolabs.antique_atlas_reborn.client.render.AtlasRenderTypes;
import net.axolabs.antique_atlas_reborn.client.render.GuiBuffer;
import net.axolabs.antique_atlas_reborn.client.render.PoseUtil;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.axolabs.antique_atlas_reborn.client.texture.ATexture;
import net.axolabs.antique_atlas_reborn.client.texture.Texture;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.config.MinimapPosition;
import net.axolabs.antique_atlas_reborn.config.MinimapShape;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.axolabs.antique_atlas_reborn.gui.GuiAtlas;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.marker.DimensionMarkersData;
import net.axolabs.antique_atlas_reborn.structure.client.StructureClientStorage;
import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.Util;
//? if >=1.21 {
import net.minecraft.client.DeltaTracker;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * HUD-миникарта, пока атлас лежит в слоте атласа (Curios / Accessories). Тайлы рисуются той же логикой, что и в атласе
 * (TileRenderIterator + TileReveal + тайлы структур) общим TileBatch. Сторона — как у атласа ({@link AtlasTurn}),
 * по взгляду поворачивается только иконка игрока; маска круга и квадрата при повороте на четверть не меняется. У края рамки тайлы режутся на мелкие куски и растушёвываются
 * альфой вершин, так что круглая маска не требует stencil. В кадре ничего не аллоцируется.
 */
public final class MinimapRenderer {
    public static final ResourceLocation LAYER = AntiqueAtlasReborn.prefix("minimap");
    public static final MinimapRenderer INSTANCE = new MinimapRenderer();

    // геометрия рамки, совпадает с текстурами textures/gui/minimap
    private static final int BAND = 10;
    private static final int PAPER_INSET = 3;
    private static final int LINE_ROW = 7;
    private static final float FADE = 6;
    private static final int FRAME_CORNER = 16;
    private static final int LABEL_CAP = 6;
    private static final int LABEL_PADDING = 5;
    private static final int LABEL_OVERLAP = 4;
    private static final int LABEL_TEXT_Y = 2;
    private static final int ROSE_INSET = 5;
    private static final int ROSE_BASE_SIZE = 96;
    private static final int PLAYER_WIDTH = 7;
    private static final int PLAYER_HEIGHT = 8;

    private static final int SEGMENTS = 96;
    private static final float[] SEGMENT_SIN = new float[SEGMENTS + 1];
    private static final float[] SEGMENT_COS = new float[SEGMENTS + 1];
    private static final float MAX_PIECE = 2;
    private static final int MAX_PIECES = 16;
    private static final float TILE_U = TileBatch.TILE_U;
    private static final float TILE_V = TileBatch.TILE_V;

    // метки игрока 20 px, метки структур 24 px при размере миникарты 96; на большой миникарте растут до x1.5
    private static final double MARKER_ICON_SCALE = 0.625;
    private static final int STRUCTURE_MIP_BIAS = 0;
    private static final float STRUCTURE_ICON_SCALE = 0.75f;
    // иконка волшебной карты 8x8 → 16 px при размере 96 (метки структур там же — 24 px)
    private static final float MAGIC_ICON_SIZE = 16;
    private static final float ICON_BASE_SIZE = 96;
    private static final float ICON_MAX_GROWTH = 1.5f;
    private static final float ZOOM_SPEED = 14;
    private static final int EFFECT_ROW = 26;
    private static final int INK = 0x4C1A0B;
    private static final int LIGHT = GuiBuffer.FULL_BRIGHT;
    private static final RenderType PLAYER_TYPE = AtlasRenderTypes.text(Textures.PLAYER.getTexture());
    // с Diorama не дальше «4c», как атлас: 2^-2 = 0.25 GUI px на блок
    private static final int DIORAMA_MIN_ZOOM = -2;
    private static final long DIORAMA_BLEND_MS = 300;

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = Math.PI * 2 * i / SEGMENTS;
            SEGMENT_SIN[i] = (float) Math.sin(angle);
            SEGMENT_COS[i] = (float) Math.cos(angle);
        }
    }

    private final TileRenderIterator tiles = new TileRenderIterator();
    private final TileBatch batch = new TileBatch();
    private final Rect chunkScope = new Rect();
    private final DioramaInkRenderer diorama = new DioramaInkRenderer();
    /** Доля диорамы, 0 — плоские тайлы; плавно идёт к цели за DIORAMA_BLEND_MS. */
    private float dioramaBlend;
    private long lastBlendFrame;

    // состояние кадра
    private float centerX, centerY, half, iconGrowth;
    private float maskEdge;
    private boolean circle;
    private float alpha = 1;
    private int white = ATexture.WHITE;
    /** Сторона диорамы в этом кадре (в пещерах — 0). */
    private int turns;

    private float displayZoom = Float.NaN;
    private long lastFrame;

    // поиск в слоте атласа — раз в тик, а не каждый кадр
    private ItemStack atlas = ItemStack.EMPTY;
    private long atlasCheckTick = Long.MIN_VALUE;

    private String coordsText = "";
    private int coordsWidth;
    private int coordsX = Integer.MIN_VALUE, coordsY, coordsZ;


    private MinimapRenderer() {
    }

    /** Шаг масштаба клавишами; сохраняется в конфиг только при реальном изменении. */
    public static void zoom(int delta) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !AtlasConfig.MINIMAP_ENABLED.get()) return;
        if (AccessoryUtil.findSlotAtlas(mc.player).isEmpty()) return;

        var old = AtlasConfig.MINIMAP_ZOOM.get();
        var zoom = Mth.clamp(old + delta, minZoom(), AtlasConfig.MINIMAP_MAX_ZOOM);
        if (zoom == old) return;
        AtlasConfig.MINIMAP_ZOOM.set(zoom);
        AtlasConfig.MINIMAP_ZOOM.save();
    }

    public static void toggle() {
        var enabled = !AtlasConfig.MINIMAP_ENABLED.get();
        AtlasConfig.MINIMAP_ENABLED.set(enabled);
        AtlasConfig.MINIMAP_ENABLED.save();

        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var message = Component.translatable("message." + AntiqueAtlasReborn.MODID + (enabled ? ".minimap.shown" : ".minimap.hidden"));
        //? if >=26.1 {
        /*player.sendOverlayMessage(message);
        *///?} else {
        player.displayClientMessage(message, true);
        //?}
    }

    /** Слой HUD: NeoForge — слой GUI, Fabric — HudRenderCallback / HudElementRegistry. */
    //? if >=1.21 {
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        render(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
    }
    //?}

    /** До 1.21 слой HUD получает доли тика числом (DeltaTracker появился в 1.21). */
    public void render(GuiGraphics graphics, float partialTick) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        var level = mc.level;
        if (player == null || level == null || mc.options.hideGui) return;
        if (!AtlasConfig.MINIMAP_ENABLED.get() || mc.screen instanceof GuiAtlas || debugScreenShown(mc)) return;

        var stack = findAtlas(player, level);
        if (stack.isEmpty()) return;

        updateZoom(Math.max(AtlasConfig.MINIMAP_ZOOM.get(), minZoom()));

        var size = AtlasConfig.MINIMAP_SIZE.get();
        var showCoords = AtlasConfig.MINIMAP_SHOW_COORDINATES.get();
        var position = AtlasConfig.MINIMAP_POSITION.get();
        var left = position.isLeft() ? AtlasConfig.MINIMAP_OFFSET_X.get() : graphics.guiWidth() - size - AtlasConfig.MINIMAP_OFFSET_X.get();
        var top = position.isTop()
                ? AtlasConfig.MINIMAP_OFFSET_Y.get()
                : graphics.guiHeight() - size - AtlasConfig.MINIMAP_OFFSET_Y.get() - (showCoords ? Textures.MINIMAP_LABEL.height() - LABEL_OVERLAP : 0);
        if (position == MinimapPosition.TOP_RIGHT) top += effectShift(player);

        half = size / 2f;
        iconGrowth = Mth.clamp(size / ICON_BASE_SIZE, 1f, ICON_MAX_GROWTH);
        centerX = left + half;
        centerY = top + half;
        maskEdge = half - LINE_ROW;
        circle = AtlasConfig.MINIMAP_SHAPE.get() == MinimapShape.CIRCLE;
        alpha = (float) (double) AtlasConfig.MINIMAP_OPACITY.get();
        white = withAlpha(0xFFFFFF, alpha);

        var px = Mth.lerp(partialTick, player.xo, player.getX());
        var pz = Mth.lerp(partialTick, player.zo, player.getZ());
        // под землёй — слой пещер: у него нет структур, метки берутся из реального измерения
        var layer = CaveView.layerFor(level, player);
        var atlasData = AtlasStorage.TILES.getData(AtlasItem.getAtlasID(stack), level);
        var worldData = atlasData.getWorldData(layer);
        var markerData = layer == level.dimension() ? worldData : atlasData.getWorldData(level.dimension());
        turns = layer == level.dimension() ? AtlasTurn.get() : 0;

        var buffer = GuiBuffer.begin(graphics);
        var poseStack = GuiBuffer.pose(graphics);
        var pose = poseStack.last();

        drawPaper(buffer, pose, left, top, size);
        var blend = prepareDiorama(graphics, player, level, layer, worldData, px, pz, left, top, size);
        var step = drawTiles(buffer, poseStack, layer, worldData, px, pz, mc.getWindow().getGuiScale(), 1 - blend);
        if (blend > 0) {
            // поверх бумаги и гаснущих тайлов — умножением, как на странице атласа
            GuiBuffer.end(graphics, buffer);
            diorama.blit(graphics, blend * alpha);
        }
        var scale = (float) Math.pow(2, displayZoom);
        if (AtlasConfig.MINIMAP_SHOW_STRUCTURES.get()) {
            var magic = AtlasItem.isMagic(stack);
            drawStructureMarkers(buffer, pose, layer, worldData, px, pz, scale, step, magic);
            if (magic) drawMagicMarkers(buffer, pose, layer, worldData, px, pz, scale);
        }
        if (AtlasConfig.MINIMAP_SHOW_MARKERS.get()) {
            var scaleIndex = Math.round(displayZoom);
            var global = AtlasStorage.GLOBAL_MARKERS.getClientData();
            if (global != null) drawMarkers(buffer, poseStack, global.getMarkersDataInWorld(level.dimension()), markerData, px, pz, scale, scaleIndex);
            var local = AtlasStorage.MARKERS.getClientMarkersData(AtlasItem.getAtlasID(stack));
            if (local != null) drawMarkers(buffer, poseStack, local.getMarkersDataInWorld(level.dimension()), markerData, px, pz, scale, scaleIndex);
        }
        if (circle) drawRim(buffer, pose);
        else drawFrame(buffer, pose, left, top, size);
        drawCompassRose(buffer, poseStack, left, top, size);
        drawPlayer(buffer, pose, (player.getViewYRot(partialTick) + 180 + AtlasTurn.degrees(turns)) * Mth.DEG_TO_RAD);
        if (showCoords) drawCoordinates(graphics, buffer, pose, mc.font, player, top + size - LABEL_OVERLAP);
        GuiBuffer.end(graphics, buffer);
    }

    private static boolean debugScreenShown(Minecraft mc) {
        //? if >=1.20.2 {
        return mc.getDebugOverlay().showDebugScreen();
        //?} else {
        /*return mc.options.renderDebug;
        *///?}
    }

    private static int minZoom() {
        return DioramaUtil.isActive() ? Math.max(AtlasConfig.MINIMAP_MIN_ZOOM, DIORAMA_MIN_ZOOM) : AtlasConfig.MINIMAP_MIN_ZOOM;
    }

    /**
     * Диорама в окне миникарты (круг или квадрат, затухание к линии рамки); под землёй — плоские тайлы пещер.
     * Центр прижат к пикселям буфера: перерисовка — только при сдвиге на пиксель.
     */
    private float prepareDiorama(GuiGraphics graphics, LocalPlayer player, ClientLevel level, ResourceKey<Level> layer,
                                 WorldData worldData, double px, double pz, int left, int top, int size) {
        var available = false;
        if (DioramaUtil.isActive() && layer == level.dimension()) {
            var scale = Math.pow(2, displayZoom);
            var pixels = scale * Minecraft.getInstance().getWindow().getGuiScale();
            int cx = left + size / 2, cy = top + size / 2;
            // мировая точка в целом GUI-пикселе центра, прижатая к пикселям буфера
            var worldX = Math.round((px - (centerX - cx) / scale) * pixels) / pixels;
            var worldZ = Math.round((pz - (centerY - cy) / scale) * pixels) / pixels;
            diorama.area(left, top, left + size, top + size, cx, cy);
            if (circle) {
                diorama.fade(left - size, top - size, left + 2 * size, top + 2 * size, 1).circle(centerX, centerY, maskEdge, FADE);
            } else {
                diorama.fade(centerX - maskEdge, centerY - maskEdge, centerX + maskEdge, centerY + maskEdge, FADE).circle(0, 0, 0, 1);
            }
            available = diorama.view(worldX, worldZ, scale, level.getSeaLevel())
                    .layer(DioramaUtil.SURFACE)
                    .turns(turns)
                    .prepare(graphics, level.dimension(), layer, worldData);
        }
        var now = Util.getMillis();
        var step = lastBlendFrame == 0 ? 0 : Math.min(now - lastBlendFrame, DIORAMA_BLEND_MS) / (float) DIORAMA_BLEND_MS;
        lastBlendFrame = now;
        dioramaBlend = Mth.clamp(dioramaBlend + (available ? step : -step), 0, 1);
        if (!diorama.hasImage()) dioramaBlend = 0;
        return dioramaBlend;
    }

    private ItemStack findAtlas(LocalPlayer player, ClientLevel level) {
        var tick = level.getGameTime();
        if (tick != atlasCheckTick) {
            atlasCheckTick = tick;
            atlas = AccessoryUtil.findSlotAtlas(player);
        }
        return atlas;
    }

    private void updateZoom(int target) {
        var now = Util.getMillis();
        if (Float.isNaN(displayZoom)) {
            displayZoom = target;
        } else if (displayZoom != target) {
            var dt = Math.min(0.25f, (now - lastFrame) / 1000f);
            displayZoom += (target - displayZoom) * (1 - (float) Math.exp(-ZOOM_SPEED * dt));
            if (Math.abs(target - displayZoom) < 0.002f) displayZoom = target;
        }
        lastFrame = now;
    }

    // ---------------------------------------------------------------- тайлы

    /** Возвращает, сколько чанков в одном тайле (для мипов меток структур). */
    private int drawTiles(QuadBuffers buffer, PoseStack poseStack, ResourceKey<Level> layer, WorldData worldData,
                          double px, double pz, double guiScale, float visible) {
        // тайлы строятся на ближайшей степени двойки, остаток плавного зума — множителем размера
        int base = Math.round(displayZoom);
        int step = base >= -1 ? 1 : 1 << (-1 - base);
        float scale = (float) Math.pow(2, displayZoom);
        float sub = 8 * step * scale;

        var radius = half / (16 * scale);
        var pcx = px / 16;
        var pcz = pz / 16;
        chunkScope.set(
                Math.floorDiv(Mth.floor(pcx - radius), step) * step - step,
                Math.floorDiv(Mth.floor(pcz - radius), step) * step - step,
                Math.floorDiv(Mth.ceil(pcx + radius), step) * step + step,
                Math.floorDiv(Mth.ceil(pcz + radius), step) * step + step);

        // прижимаем сетку к физическим пикселям, чтобы тайлы не «плыли»
        float originX = snap(centerX + (float) ((chunkScope.minX * 16 - px) * scale), guiScale) - centerX;
        float originZ = snap(centerY + (float) ((chunkScope.minY * 16 - pz) * scale), guiScale) - centerY;

        if (visible <= 0) return step;
        batch.alpha(alpha * visible);
        tiles.setOverlay(StructureClientStorage.getTiles(layer))
                .setReveal(TileReveal.get(layer))
                .reset(worldData, chunkScope, step);
        while (tiles.hasNext()) {
            var quartet = tiles.next();
            for (int k = 0; k < 4; k++) {
                var subtile = quartet.get(k);
                if (subtile.texture == null || subtile.isInvisible()) continue;
                addSubtile(subtile.texture, subtile, originX + subtile.x * sub, originZ + subtile.y * sub, sub);
            }
        }
        poseStack.pushPose();
        if (turns != 0) {
            poseStack.translate(centerX, centerY, 0);
            PoseUtil.rotate(poseStack, Axis.ZP, AtlasTurn.degrees(turns));
            poseStack.translate(-centerX, -centerY, 0);
        }
        batch.draw(buffer, poseStack.last(), LIGHT);
        poseStack.popPose();
        return step;
    }

    private void addSubtile(TileTexture texture, SubTile subtile, float x, float y, float size) {
        var reach = size * 0.7072f;
        var center = shapeDistance(x + size / 2, y + size / 2);
        if (center - reach >= maskEdge) return;

        float u0 = subtile.getTextureU() * TILE_U, v0 = subtile.getTextureV() * TILE_V;
        float tl = subtile.alphaTopLeft, tr = subtile.alphaTopRight, bl = subtile.alphaBottomLeft, br = subtile.alphaBottomRight;
        if (center + reach <= maskEdge - FADE) {
            addQuad(texture, x, y, x + size, y + size, u0, v0, u0 + TILE_U, v0 + TILE_V, tl, tr, bl, br);
            return;
        }

        // у края рамки режем на куски не больше MAX_PIECE, чтобы альфа вершин честно повторяла маску
        int n = Mth.clamp(Mth.ceil(size / MAX_PIECE), 1, MAX_PIECES);
        float piece = size / n, du = TILE_U / n, dv = TILE_V / n;
        for (int j = 0; j < n; j++) {
            float fy0 = j / (float) n, fy1 = (j + 1) / (float) n;
            float py = y + j * piece;
            for (int i = 0; i < n; i++) {
                float fx0 = i / (float) n, fx1 = (i + 1) / (float) n;
                float qx = x + i * piece;
                float a0 = bilinear(tl, tr, bl, br, fx0, fy0) * mask(qx, py);
                float a1 = bilinear(tl, tr, bl, br, fx1, fy0) * mask(qx + piece, py);
                float a2 = bilinear(tl, tr, bl, br, fx0, fy1) * mask(qx, py + piece);
                float a3 = bilinear(tl, tr, bl, br, fx1, fy1) * mask(qx + piece, py + piece);
                if (a0 <= 0 && a1 <= 0 && a2 <= 0 && a3 <= 0) continue;
                float qu = u0 + i * du, qv = v0 + j * dv;
                addQuad(texture, qx, py, qx + piece, py + piece, qu, qv, qu + du, qv + dv, a0, a1, a2, a3);
            }
        }
    }

    /** Квад в координатах карты (от центра) с альфой углов TL, TR, BL, BR. */
    private void addQuad(TileTexture texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1,
                         float tl, float tr, float bl, float br) {
        batch.add(texture, centerX + x0, centerY + y0, centerX + x1, centerY + y1, u0, v0, u1, v1, tl, tr, bl, br);
    }

    /** 1 внутри окна карты, плавно к 0 у внутренней чернильной линии рамки. */
    private float mask(float x, float y) {
        var t = Mth.clamp((maskEdge - shapeDistance(x, y)) / FADE, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** «Радиус» точки от центра карты: евклидов для круга, по большей оси для квадрата. */
    private float shapeDistance(float x, float y) {
        return circle ? Mth.sqrt(x * x + y * y) : Math.max(Math.abs(x), Math.abs(y));
    }

    // ---------------------------------------------------------------- метки

    private void drawStructureMarkers(QuadBuffers buffer, PoseStack.Pose pose, ResourceKey<Level> layer, WorldData worldData,
                                      double px, double pz, float scale, int step, boolean magic) {
        var markers = StructureClientStorage.getMarkers(layer, magic);
        for (int i = 0, n = markers.size(); i < n; i++) {
            var marker = markers.get(i);
            // сначала дешёвое попадание в видимые чанки, потом всё остальное
            if (marker.chunkX() < chunkScope.minX || marker.chunkX() > chunkScope.maxX
                    || marker.chunkZ() < chunkScope.minY || marker.chunkZ() > chunkScope.maxY) continue;
            var texture = marker.texture();
            if (!texture.isVisible(step)) continue;

            float sx = turnedX((marker.x() - px) * scale, (marker.z() - pz) * scale);
            float sy = turnedY((marker.x() - px) * scale, (marker.z() - pz) * scale);
            if (shapeDistance(sx, sy) > half - PAPER_INSET - texture.hudHalfSize(step, STRUCTURE_MIP_BIAS, STRUCTURE_ICON_SCALE * iconGrowth)) continue;
            if (!marker.isDiscovered(worldData)) continue;
            texture.drawWithLight(buffer, pose, Math.round(centerX + sx), Math.round(centerY + sy), step, STRUCTURE_MIP_BIAS, STRUCTURE_ICON_SCALE * iconGrowth, LIGHT, white);
        }
    }

    /** Метки волшебного атласа: по разведанному чанку старта. В слое пещер список пуст. */
    private void drawMagicMarkers(QuadBuffers buffer, PoseStack.Pose pose, ResourceKey<Level> layer, WorldData worldData,
                                  double px, double pz, float scale) {
        var markers = StructureClientStorage.getMagicMarkers(layer);
        var halfSize = MAGIC_ICON_SIZE * iconGrowth / 2;
        for (int i = 0, n = markers.size(); i < n; i++) {
            var marker = markers.get(i);
            if (marker.chunkX() < chunkScope.minX || marker.chunkX() > chunkScope.maxX
                    || marker.chunkZ() < chunkScope.minY || marker.chunkZ() > chunkScope.maxY) continue;
            float sx = turnedX((marker.x() - px) * scale, (marker.z() - pz) * scale);
            float sy = turnedY((marker.x() - px) * scale, (marker.z() - pz) * scale);
            if (shapeDistance(sx, sy) > half - PAPER_INSET - halfSize) continue;
            if (!marker.isVisible(worldData)) continue;
            float x = Math.round(centerX + sx), y = Math.round(centerY + sy);
            ATexture.quad(buffer.getBuffer(AtlasRenderTypes.text(marker.icon())), pose, x - halfSize, y - halfSize, x + halfSize, y + halfSize,
                    0, 0, 1, 1, white, LIGHT);
        }
    }

    private void drawMarkers(QuadBuffers buffer, PoseStack poseStack, @Nullable DimensionMarkersData data, WorldData worldData,
                             double px, double pz, float scale, int scaleIndex) {
        if (data == null) return;
        var minX = DimensionMarkersData.toBucket(chunkScope.minX);
        var minZ = DimensionMarkersData.toBucket(chunkScope.minY);
        var maxX = DimensionMarkersData.toBucket(chunkScope.maxX);
        var maxZ = DimensionMarkersData.toBucket(chunkScope.maxY);
        for (int bx = minX; bx <= maxX; bx++) {
            for (int bz = minZ; bz <= maxZ; bz++) {
                var markers = data.getMarkersAtChunk(bx, bz);
                if (markers == null) continue;
                for (int i = 0, n = markers.size(); i < n; i++) {
                    var marker = markers.get(i);
                    var type = marker.getMarkerType();
                    if (type.shouldHide(false, scaleIndex)) continue;

                    var size = type.getRenderSize(MARKER_ICON_SCALE * iconGrowth, scale);
                    if (size <= 0) continue;
                    float sx = turnedX((marker.getX() - px) * scale, (marker.getZ() - pz) * scale);
                    float sy = turnedY((marker.getX() - px) * scale, (marker.getZ() - pz) * scale);
                    if (shapeDistance(sx, sy) > half - PAPER_INSET - size / 2f) continue;
                    if (!marker.isVisibleAhead() && !worldData.hasTileAt(marker.getChunkX(), marker.getChunkZ())) continue;

                    type.calculateMip(MARKER_ICON_SCALE * iconGrowth, scale, 1);
                    var texture = type.getTexture();
                    var accent = type.getTextureAccent();
                    type.resetMip();
                    if (texture == null) continue;

                    var x = Math.round(centerX + sx - (float) (size * type.getCenterX()));
                    var y = Math.round(centerY + sy - (float) (size * type.getCenterY()));
                    texture.drawWithLight(buffer, poseStack, x, y, size, size, LIGHT, white);
                    if (accent != null) accent.drawWithLight(buffer, poseStack, x, y, size, size, LIGHT,
                            withAlpha(ColorUtil.opaque(marker.getColor()), alpha));
                }
            }
        }
    }

    // ---------------------------------------------------------------- оформление

    private void drawPaper(QuadBuffers buffer, PoseStack.Pose pose, int left, int top, int size) {
        var consumer = buffer.getBuffer(Textures.MINIMAP_PAPER.getRenderType());
        if (!circle) {
            ATexture.quad(consumer, pose, left + PAPER_INSET, top + PAPER_INSET, left + size - PAPER_INSET, top + size - PAPER_INSET,
                    PAPER_INSET / (float) size, PAPER_INSET / (float) size, 1 - PAPER_INSET / (float) size, 1 - PAPER_INSET / (float) size,
                    white, LIGHT);
            return;
        }
        // веер из вырожденных квадов: центр, следующая точка, текущая (обход как у ATexture.quad)
        var radius = half - PAPER_INSET;
        for (int i = 0; i < SEGMENTS; i++) {
            float x0 = centerX + SEGMENT_SIN[i] * radius, y0 = centerY - SEGMENT_COS[i] * radius;
            float x1 = centerX + SEGMENT_SIN[i + 1] * radius, y1 = centerY - SEGMENT_COS[i + 1] * radius;
            paperVertex(consumer, pose, centerX, centerY, left, top, size);
            paperVertex(consumer, pose, x1, y1, left, top, size);
            paperVertex(consumer, pose, x0, y0, left, top, size);
            paperVertex(consumer, pose, x0, y0, left, top, size);
        }
    }

    private void paperVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, int left, int top, int size) {
        VertexUtil.vertex(consumer, pose, x, y, 0, white, (x - left) / size, (y - top) / size, LIGHT);
    }

    /** Круглая рамка: полоса rim.png, свёрнутая в кольцо, от севера по часовой. */
    private void drawRim(QuadBuffers buffer, PoseStack.Pose pose) {
        var consumer = buffer.getBuffer(Textures.MINIMAP_RIM.getRenderType());
        var outer = half;
        var inner = half - BAND;
        for (int i = 0; i < SEGMENTS; i++) {
            float ax = SEGMENT_SIN[i], ay = -SEGMENT_COS[i];
            float bx = SEGMENT_SIN[i + 1], by = -SEGMENT_COS[i + 1];
            float u0 = i / (float) SEGMENTS, u1 = (i + 1) / (float) SEGMENTS;
            VertexUtil.vertex(consumer, pose, centerX + ax * inner, centerY + ay * inner, 0, white, u0, 1, LIGHT);
            VertexUtil.vertex(consumer, pose, centerX + bx * inner, centerY + by * inner, 0, white, u1, 1, LIGHT);
            VertexUtil.vertex(consumer, pose, centerX + bx * outer, centerY + by * outer, 0, white, u1, 0, LIGHT);
            VertexUtil.vertex(consumer, pose, centerX + ax * outer, centerY + ay * outer, 0, white, u0, 0, LIGHT);
        }
    }

    /** Квадратная рамка 9-slice: углы как есть, края повторяются кусками, середина пустая. */
    private void drawFrame(QuadBuffers buffer, PoseStack.Pose pose, int left, int top, int size) {
        var texture = Textures.MINIMAP_FRAME;
        var consumer = buffer.getBuffer(texture.getRenderType());
        int c = FRAME_CORNER, t = texture.width(), mid = t - 2 * c;
        int right = left + size, bottom = top + size;

        blit(consumer, pose, texture, left, top, c, c, 0, 0);
        blit(consumer, pose, texture, right - c, top, c, c, t - c, 0);
        blit(consumer, pose, texture, left, bottom - c, c, c, 0, t - c);
        blit(consumer, pose, texture, right - c, bottom - c, c, c, t - c, t - c);
        for (int x = left + c; x < right - c; x += mid) {
            var w = Math.min(mid, right - c - x);
            blit(consumer, pose, texture, x, top, w, c, c, 0);
            blit(consumer, pose, texture, x, bottom - c, w, c, c, t - c);
        }
        for (int y = top + c; y < bottom - c; y += mid) {
            var h = Math.min(mid, bottom - c - y);
            blit(consumer, pose, texture, left, y, c, h, 0, c);
            blit(consumer, pose, texture, right - c, y, c, h, t - c, c);
        }
    }

    /**
     * Роза ветров сверху на рамке, центром на чернильной линии. 1 GUI px на тексель,
     * у больших миникарт — целое кратное, чтобы пиксели оставались чёткими.
     */
    private void drawCompassRose(QuadBuffers buffer, PoseStack poseStack, int left, int top, int size) {
        var texture = Textures.COMPASS_ROSE;
        var scale = Math.max(1, size / ROSE_BASE_SIZE);
        int width = texture.width() * scale, height = texture.height() * scale;
        int x = left + (size - width) / 2, y = top + ROSE_INSET - height / 2;
        poseStack.pushPose();
        if (turns != 0) {
            poseStack.translate(x + width / 2f, y + height / 2f, 0);
            PoseUtil.rotate(poseStack, Axis.ZP, AtlasTurn.degrees(turns));
            poseStack.translate(-x - width / 2f, -y - height / 2f, 0);
        }
        texture.drawWithLight(buffer, poseStack, x, y, width, height, LIGHT, white);
        poseStack.popPose();
    }

    private void drawPlayer(QuadBuffers buffer, PoseStack.Pose pose, float angle) {
        float c = Mth.cos(angle), s = Mth.sin(angle);
        float hw = PLAYER_WIDTH / 2f, hh = PLAYER_HEIGHT / 2f;
        // углы иконки: TL, TR, BR, BL, повёрнутые по часовой на angle
        float x0 = centerX + c * -hw - s * -hh, y0 = centerY + s * -hw + c * -hh;
        float x1 = centerX + c * hw - s * -hh, y1 = centerY + s * hw + c * -hh;
        float x2 = centerX + c * hw - s * hh, y2 = centerY + s * hw + c * hh;
        float x3 = centerX + c * -hw - s * hh, y3 = centerY + s * -hw + c * hh;
        var consumer = buffer.getBuffer(PLAYER_TYPE);
        VertexUtil.vertex(consumer, pose, x3, y3, 0, white, 0, 1, LIGHT);
        VertexUtil.vertex(consumer, pose, x2, y2, 0, white, 1, 1, LIGHT);
        VertexUtil.vertex(consumer, pose, x1, y1, 0, white, 1, 0, LIGHT);
        VertexUtil.vertex(consumer, pose, x0, y0, 0, white, 0, 0, LIGHT);
    }

    /** Табличка 3-slice с координатами чернилами; строка пересобирается только при смене блока. */
    private void drawCoordinates(GuiGraphics graphics, QuadBuffers buffer, PoseStack.Pose pose, Font font, LocalPlayer player, int y) {
        int bx = player.getBlockX(), by = player.getBlockY(), bz = player.getBlockZ();
        if (bx != coordsX || by != coordsY || bz != coordsZ) {
            coordsX = bx;
            coordsY = by;
            coordsZ = bz;
            coordsText = bx + ", " + by + ", " + bz;
            coordsWidth = font.width(coordsText);
        }

        var texture = Textures.MINIMAP_LABEL;
        var consumer = buffer.getBuffer(texture.getRenderType());
        int width = coordsWidth + LABEL_PADDING * 2, height = texture.height();
        int left = Math.round(centerX - width / 2f), right = left + width;
        int cap = LABEL_CAP, mid = texture.width() - cap * 2;
        blit(consumer, pose, texture, left, y, cap, height, 0, 0);
        for (int x = left + cap; x < right - cap; x += mid) {
            blit(consumer, pose, texture, x, y, Math.min(mid, right - cap - x), height, cap, 0);
        }
        blit(consumer, pose, texture, right - cap, y, cap, height, texture.width() - cap, 0);

        // текст поверх таблички: сначала отдать её квады
        GuiBuffer.end(graphics, buffer);
        graphics.drawString(font, coordsText, left + LABEL_PADDING, y + LABEL_TEXT_Y, withAlpha(INK, alpha), false);
    }

    /** Кусок текстуры 1:1 в пикселях GUI. */
    private void blit(VertexConsumer consumer, PoseStack.Pose pose, Texture texture, int x, int y, int width, int height, int u, int v) {
        float tw = texture.width(), th = texture.height();
        ATexture.quad(consumer, pose, x, y, x + width, y + height, u / tw, v / th, (u + width) / tw, (v + height) / th, white, LIGHT);
    }

    // ---------------------------------------------------------------- утилиты

    /** Значки эффектов в правом верхнем углу: ряд полезных и ряд вредных, миникарта уходит под них. */
    private static int effectShift(LocalPlayer player) {
        var effects = player.getActiveEffects();
        if (effects.isEmpty()) return 0;
        var beneficial = false;
        for (var effect : effects) {
            if (!effect.showIcon()) continue;
            //? if >=1.20.5 {
            if (!effect.getEffect().value().isBeneficial()) return EFFECT_ROW * 2;
            //?} else {
            /*if (!effect.getEffect().isBeneficial()) return EFFECT_ROW * 2;
            *///?}
            beneficial = true;
        }
        return beneficial ? EFFECT_ROW : 0;
    }

    /** Смещение от игрока по миру (GUI-пиксели) — в смещение на миникарте с учётом стороны. */
    private float turnedX(double dx, double dz) {
        return (float) AtlasTurn.u(turns, dx, dz);
    }

    private float turnedY(double dx, double dz) {
        return (float) AtlasTurn.w(turns, dx, dz);
    }

    private static float snap(float value, double guiScale) {
        return (float) (Math.round(value * guiScale) / guiScale);
    }

    private static float bilinear(float tl, float tr, float bl, float br, float fx, float fy) {
        var top = tl + (tr - tl) * fx;
        var bottom = bl + (br - bl) * fx;
        return top + (bottom - top) * fy;
    }

    private static int withAlpha(int rgb, float alpha) {
        return Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
