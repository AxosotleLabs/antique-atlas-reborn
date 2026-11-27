package net.axolabs.antique_atlas_reborn.client.diorama;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axolabs.antique_atlas_reborn.client.AtlasTurn;
import net.axolabs.antique_atlas_reborn.client.TileReveal;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import static net.axolabs.antique_atlas_reborn.client.diorama.InkSurface.MASK_SIZE;

/**
 * Карта в виде диорамы (мод Diorama) акварелью по бумаге — для страницы атласа, HUD-миникарты и книги в руке.
 * <p>
 * Диорама рисуется в offscreen-буфер, затем шейдер акварели приглушает цвета, маскирует
 * разведанным атласом (новые чанки проявляются по {@link TileReveal}, как плоские тайлы) и растягивает
 * картинку по вертикали в 1/sin(наклона): мировые X/Z остаются как у плоской карты, метки и клики не меняются.
 * Повёрнутая диорама ({@link #turns}) смотрит с другой стороны: маска строится в её повёрнутых координатах.
 * При смене стороны старая композиция держится на экране, пока Diorama печёт новую сторону ({@link #isTurning}),
 * и только потом кроссфейдится в новую — без провала в плоские тайлы.
 * Готовая композиция умножается на бумагу; когда меняется содержимое
 * (допеклись тайлы, сменился слой), новая композиция кроссфейдится поверх прошлой.
 * Видеопамять и рендер версии MC — в {@link InkSurface}, здесь только когда и что перерисовать.
 * <p>
 * Два вида буферов:
 * <ul>
 *     <li>экранные ({@link #DioramaInkRenderer()}) — размером с окно и в координатах GUI, так LOD Diorama
 *     совпадает с экраном; общие для атласа и миникарты — они никогда не видны одновременно;</li>
 *     <li>свои фиксированного размера ({@link #DioramaInkRenderer(int, int)}) — для книги в руке: видна вместе с
 *     миникартой, рисуется не в GUI. Диорама рисуется в них со своей ортопроекцией и без scissor.</li>
 * </ul>
 * Буферы перерисовываются только при смене вида, данных или раз в {@link #IDLE_REFRESH_MS}
 * (пока Diorama печёт — чаще); в остальных кадрах — один блит.
 */
public final class DioramaInkRenderer {
    private static final long IDLE_REFRESH_MS = 1000;
    private static final long BAKING_REFRESH_MS = 250;
    private static final long CROSSFADE_MS = 300;
    // сколько ждать новую сторону: не меньше одного обновления, не дольше — иначе покажем, что успело испечься
    private static final long TURN_HOLD_MIN_MS = 150;
    private static final long TURN_HOLD_MAX_MS = 4000;
    // запас вокруг видимой области диорамы
    private static final int MARGIN = 4;

    private static final Targets SCREEN = new Targets(0, 0);

    private final Targets targets;

    /** Последняя попытка нарисовать диораму удалась. */
    private boolean available;
    /** В композиции лежит картинка для текущей геометрии. */
    private boolean imageValid;
    private boolean revealing;
    private long lastRedraw;
    private long lastDataVersion;
    private long crossfadeStart = Long.MIN_VALUE;
    /** Сторона сменилась: на экране прошлая композиция, новая печётся в текущую. */
    private boolean holding;
    private long holdStart;
    private int maskOriginX, maskOriginZ;

    // вид, GUI-пиксели (для своих буферов — их GUI: пиксель буфера * guiScale)
    private int left, top, right, bottom, centerX, centerY;
    private float fadeLeft, fadeTop, fadeRight, fadeBottom, fadeWidth;
    private float circleX, circleY, circleRadius, circleFade = 1;
    private double worldX, worldZ, scale, groundY;
    private int layer = DioramaUtil.SURFACE;
    private int turns;

    // по чему построены буферы: геометрия
    private int drawnLeft, drawnTop, drawnRight, drawnBottom, drawnCenterX, drawnCenterY;
    private float drawnGuiWidth, drawnGuiHeight;
    private double drawnWorldX, drawnWorldZ, drawnScale, drawnGroundY, drawnSin;
    private float drawnCircleRadius;
    // и содержимое
    private @Nullable ResourceKey<Level> drawnDimension;
    private @Nullable WorldData drawnData;
    private int drawnLayer;
    private int drawnTurns;


    /** Экранные буферы: координаты — GUI окна. */
    public DioramaInkRenderer() {
        this.targets = SCREEN;
    }

    /** Свои буферы примерно width x height пикселей (уточняются до кратных guiScale); координаты — {@link #guiWidth()}. */
    public DioramaInkRenderer(int width, int height) {
        this.targets = new Targets(width, height);
    }

    /** Прямоугольник карты и её центр. */
    public DioramaInkRenderer area(int left, int top, int right, int bottom, int centerX, int centerY) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.centerX = centerX;
        this.centerY = centerY;
        return this;
    }

    /** Затухание к краю прямоугольника, как у тайлов (TileBatch). */
    public DioramaInkRenderer fade(float left, float top, float right, float bottom, float width) {
        this.fadeLeft = left;
        this.fadeTop = top;
        this.fadeRight = right;
        this.fadeBottom = bottom;
        this.fadeWidth = width;
        return this;
    }

    /** Круглое окно (миникарта); radius <= 0 — без круга. */
    public DioramaInkRenderer circle(float x, float y, float radius, float fade) {
        this.circleX = x;
        this.circleY = y;
        this.circleRadius = radius;
        this.circleFade = fade;
        return this;
    }

    /** Мировая точка в центре карты, GUI-пикселей на блок и высота, по которой сверяются X/Z. */
    public DioramaInkRenderer view(double worldX, double worldZ, double scale, double groundY) {
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.scale = scale;
        this.groundY = groundY;
        return this;
    }

    /** Слой Diorama: {@link DioramaUtil#SURFACE} или высота среза пещер. */
    public DioramaInkRenderer layer(int layer) {
        this.layer = layer;
        return this;
    }

    /** Сторона, с которой смотрит диорама ({@link AtlasTurn}): 0 — с юга на север. */
    public DioramaInkRenderer turns(int turns) {
        this.turns = turns;
        return this;
    }

    /** Ширина области своих буферов в их GUI-пикселях (для экранных — GUI окна). */
    public int guiWidth() {
        return (int) targets.guiWidth();
    }

    public int guiHeight() {
        return (int) targets.guiHeight();
    }

    /** Пикселей своих буферов на их GUI-пиксель. */
    public static int pixelsPerGuiPixel() {
        return Targets.pixelScale();
    }

    /**
     * Обновляет буферы, если нужно.
     * @param graphics GUI текущего кадра; для своих буферов не нужна
     * @param dimension измерение Diorama
     * @param atlasLayer ключ данных атласа (измерение или его слой пещер) — для проявления новых чанков
     * @return false — диорама сейчас недоступна, нужно рисовать плоские тайлы
     */
    public boolean prepare(@Nullable GuiGraphics graphics, ResourceKey<Level> dimension, ResourceKey<Level> atlasLayer, WorldData data) {
        if (!DioramaUtil.isLoaded() || !AtlasShaders.ready()) return false;
        var sin = DioramaUtil.pitchSin();
        if (sin < 0.1 || sin > 1) return false;
        if (!targets.offscreen() && graphics == null) return false;

        if (targets.ensure() || targets.owner != this) {
            targets.owner = this;
            imageValid = false;
            crossfadeStart = Long.MIN_VALUE;
        }
        var surface = targets.surface();
        var guiWidth = targets.guiWidth();
        var guiHeight = targets.guiHeight();
        var now = Util.getMillis();
        var version = DioramaUtil.dataVersion();
        var refresh = DioramaUtil.isBaking() ? BAKING_REFRESH_MS : IDLE_REFRESH_MS;
        var geometry = !imageValid || geometryChanged(guiWidth, guiHeight, sin);
        var turned = imageValid && !geometry && turns != drawnTurns;
        var content = dimension != drawnDimension || data != drawnData || layer != drawnLayer || turns != drawnTurns;
        if (holding && geometry) {
            holding = false;
            crossfadeStart = Long.MIN_VALUE;
        }
        // неудачная попытка (нет карты Diorama) повторяется не чаще, чем обычное обновление
        if (geometry || content || version != lastDataVersion || now - lastRedraw >= refresh) {
            // при сдвиге и зуме кроссфейд дал бы двоение — только смена содержимого;
            // пока держим прошлую сторону, она уже лежит в previous — не затираем
            var crossfade = !geometry && imageValid && !holding;
            surface.begin(graphics, guiWidth, guiHeight);
            var drawn = redraw(surface, dimension, atlasLayer, data, sin, crossfade, guiWidth, guiHeight);
            surface.end();
            lastRedraw = now;
            lastDataVersion = version;
            available = drawn;
            if (drawn) {
                imageValid = true;
                if (crossfade && turned) {
                    holding = true;
                    holdStart = now;
                } else if (crossfade) {
                    crossfadeStart = now;
                }
            } else if (geometry) {
                imageValid = false;
            }
        } else if (revealing && available) {
            // новые чанки проявляются: только маска и композиция, диорама та же
            surface.begin(graphics, guiWidth, guiHeight);
            composite(surface, atlasLayer, data, guiWidth, guiHeight, sin, false);
            surface.end();
        }
        if (holding) {
            var waited = now - holdStart;
            if (waited >= TURN_HOLD_MAX_MS || waited >= TURN_HOLD_MIN_MS && !DioramaUtil.isBaking()) {
                holding = false;
                crossfadeStart = now;
            }
        }
        return available;
    }

    /** Сторона сменилась, а на экране ещё прошлая: метки и клики пока должны смотреть по-старому. */
    public boolean isTurning() {
        return holding;
    }

    /** Есть композиция для текущего вида (в том числе от последней удачной попытки — для плавного ухода). */
    public boolean hasImage() {
        return imageValid && targets.owner == this;
    }

    /** Умножить композицию на GUI-страницу (экранные буферы); amount — доля диорамы (0 — чистая бумага). */
    public void blit(GuiGraphics graphics, float amount) {
        if (amount <= 0 || !hasImage()) return;
        float guiWidth = targets.guiWidth(), guiHeight = targets.guiHeight();
        // акварель на бумаге: результат умножается на страницу, сквозь краски видно зерно пергамента
        targets.surface().blit(graphics, left, top, right, bottom,
                left / guiWidth, 1 - top / guiHeight, right / guiWidth, 1 - bottom / guiHeight, mix(), Mth.clamp(amount, 0, 1));
    }

    /**
     * Композиция квадом (x0, y0)-(x1, y1) в мире поверх страницы, умножением на неё (книга в руке).
     * amount — доля диорамы, 0 — чистая бумага.
     */
    public void drawPage(PoseStack pose, QuadBuffers buffer, float x0, float y0, float x1, float y1, float amount) {
        if (amount <= 0 || !hasImage()) return;
        targets.surface().drawPage(pose, buffer, x0, y0, x1, y1, mix(), Mth.clamp(amount, 0, 1));
    }

    /** Свои буферы освобождаются; экранные остаются следующему владельцу. */
    public void close() {
        imageValid = false;
        holding = false;
        available = false;
        drawnData = null;
        drawnDimension = null;
        if (targets.owner == this) targets.owner = null;
        if (targets.offscreen()) targets.destroy();
    }

    /** Доля новой композиции в кроссфейде, сглаженная. */
    private float mix() {
        if (holding) return 0;
        var mix = crossfadeStart == Long.MIN_VALUE ? 1 : Mth.clamp((Util.getMillis() - crossfadeStart) / (float) CROSSFADE_MS, 0, 1);
        return mix * mix * (3 - 2 * mix);
    }

    private boolean geometryChanged(float guiWidth, float guiHeight, double sin) {
        return left != drawnLeft || top != drawnTop || right != drawnRight || bottom != drawnBottom
                || centerX != drawnCenterX || centerY != drawnCenterY || guiWidth != drawnGuiWidth || guiHeight != drawnGuiHeight
                || worldX != drawnWorldX || worldZ != drawnWorldZ || scale != drawnScale || groundY != drawnGroundY
                || sin != drawnSin || circleRadius != drawnCircleRadius;
    }

    private boolean redraw(InkSurface surface, ResourceKey<Level> dimension, ResourceKey<Level> atlasLayer, WorldData data,
                           double sin, boolean crossfade, float guiWidth, float guiHeight) {
        drawnDimension = dimension;
        drawnData = data;
        drawnLayer = layer;
        drawnTurns = turns;
        drawnLeft = left;
        drawnTop = top;
        drawnRight = right;
        drawnBottom = bottom;
        drawnCenterX = centerX;
        drawnCenterY = centerY;
        drawnGuiWidth = guiWidth;
        drawnGuiHeight = guiHeight;
        drawnWorldX = worldX;
        drawnWorldZ = worldZ;
        drawnScale = scale;
        drawnGroundY = groundY;
        drawnSin = sin;
        drawnCircleRadius = circleRadius;

        // диорама: область, сжатая по вертикали в sin раз, с центром там же, где центр карты
        var halfWidth = Math.max(centerX - left, right - centerX) + MARGIN;
        var halfHeight = (int) Math.ceil(Math.max(centerY - top, bottom - centerY) * sin) + MARGIN;
        var drawn = surface.drawDiorama(graphics -> DioramaUtil.draw(graphics, dimension, layer, centerX - halfWidth, centerY - halfHeight,
                halfWidth * 2, halfHeight * 2, worldX, worldZ, groundY, scale, turns));
        return drawn && composite(surface, atlasLayer, data, guiWidth, guiHeight, sin, crossfade);
    }

    /** Маска и акварель в композицию; при кроссфейде прошлая композиция уходит в previous. */
    private boolean composite(InkSurface surface, ResourceKey<Level> atlasLayer, WorldData data, float guiWidth, float guiHeight,
                              double sin, boolean crossfade) {
        if (!fillMask(surface, atlasLayer, data)) return false;
        if (crossfade) surface.swap();
        surface.composite(new InkParams(left, top, right, bottom, guiWidth, guiHeight, centerX, centerY, (float) sin,
                (float) (1 / (scale * 16 * MASK_SIZE)),
                (float) ((viewU() / 16 - maskOriginX) / MASK_SIZE), (float) ((viewW() / 16 - maskOriginZ) / MASK_SIZE),
                fadeLeft, fadeTop, fadeRight, fadeBottom, fadeWidth, circleX, circleY, circleRadius, circleFade));
        return true;
    }

    /**
     * Чанки атласа вокруг видимой области: r — разведан, g — проявление; false — область шире маски.
     * Клетки маски — чанки в повёрнутых координатах диорамы; при повороте на четверть чанк в чанк.
     */
    private boolean fillMask(InkSurface surface, ResourceKey<Level> atlasLayer, WorldData data) {
        var chunkPx = scale * 16;
        var originX = (int) Math.floor((viewU() + (left - centerX) / scale) / 16) - 1;
        var originZ = (int) Math.floor((viewW() + (top - centerY) / scale) / 16) - 1;
        var spanX = (int) Math.ceil((right - left) / chunkPx) + 3;
        var spanZ = (int) Math.ceil((bottom - top) / chunkPx) + 3;
        if (spanX >= MASK_SIZE || spanZ >= MASK_SIZE) return false;

        var image = surface.mask();
        var reveal = TileReveal.get(atlasLayer);
        var now = Util.getMillis();
        revealing = false;
        image.fillRect(0, 0, MASK_SIZE, MASK_SIZE, 0);
        for (int z = 1; z < spanZ; z++) {
            for (int x = 1; x < spanX; x++) {
                // центр клетки маски обратно в мир
                double u = (originX + x) * 16 + 8, w = (originZ + z) * 16 + 8;
                int cx = Mth.floor(AtlasTurn.x(turns, u, w) / 16), cz = Mth.floor(AtlasTurn.z(turns, u, w) / 16);
                if (!data.hasTileAt(cx, cz)) continue;
                var shown = reveal == null ? 1 : TileReveal.progress(reveal, cx, cz, now);
                if (shown < 1) revealing = true;
                // ABGR: r = 255 (разведан), g = доля проявления
                //? if >=1.21.2 {
                /*image.setPixelABGR(x, z, 0xFF0000FF | Math.round(shown * 255) << 8);
                *///?} else {
                image.setPixelRGBA(x, z, 0xFF0000FF | Math.round(shown * 255) << 8);
                //?}
            }
        }
        surface.uploadMask();
        maskOriginX = originX;
        maskOriginZ = originZ;
        return true;
    }

    private double viewU() {
        return AtlasTurn.u(turns, worldX, worldZ);
    }

    private double viewW() {
        return AtlasTurn.w(turns, worldX, worldZ);
    }

    /** Буферы одного вида (экранные общие) и чей вид в них сейчас лежит. */
    private static final class Targets {
        // 0 — размером с окно
        private final int wantedWidth, wantedHeight;
        private @Nullable InkSurface surface;
        private @Nullable DioramaInkRenderer owner;


        Targets(int wantedWidth, int wantedHeight) {
            this.wantedWidth = wantedWidth;
            this.wantedHeight = wantedHeight;
        }

        boolean offscreen() {
            return wantedWidth > 0;
        }

        InkSurface surface() {
            if (surface == null) surface = InkSurface.create(offscreen());
            return surface;
        }

        /** Размер области в GUI-пикселях буферов; известен и до их создания. */
        float guiWidth() {
            var window = Minecraft.getInstance().getWindow();
            return offscreen() ? Math.max(1, wantedWidth / pixelScale()) : (float) (window.getWidth() / window.getGuiScale());
        }

        float guiHeight() {
            var window = Minecraft.getInstance().getWindow();
            return offscreen() ? Math.max(1, wantedHeight / pixelScale()) : (float) (window.getHeight() / window.getGuiScale());
        }

        /** Пикселей своего буфера на его GUI-пиксель: целый guiScale окна. */
        static int pixelScale() {
            return Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
        }

        /** @return true — буферы созданы или сменили размер (старое содержимое недействительно). */
        boolean ensure() {
            var window = Minecraft.getInstance().getWindow();
            if (offscreen()) {
                // целое число GUI-пикселей: пиксель буфера = пиксель экрана, LOD Diorama выбирается как на экране
                var scale = pixelScale();
                return surface().ensure((int) guiWidth() * scale, (int) guiHeight() * scale);
            }
            return surface().ensure(window.getWidth(), window.getHeight());
        }

        void destroy() {
            if (surface != null) surface.close();
            surface = null;
            owner = null;
        }
    }
}
