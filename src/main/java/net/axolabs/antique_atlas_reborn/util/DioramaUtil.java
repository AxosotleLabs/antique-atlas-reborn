package net.axolabs.antique_atlas_reborn.util;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.compat.DioramaCompat;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.config.AtlasStyle;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Diorama необязателен: без него все методы — заглушки, классы Diorama не грузятся.
 * Внутренний API Diorama быстро меняется, поэтому любая ошибка при вызове выключает компат до перезапуска
 * (атлас откатывается на плоские тайлы).
 */
public final class DioramaUtil {
    public static final String MODID = "diorama";
    /** Слой Diorama «вид сверху»; любой другой — срез пещер на этой высоте. */
    public static final int SURFACE = Integer.MIN_VALUE;

    /** Слои HUD Diorama на NeoForge, которые атлас отменяет. */
    public static final ResourceLocation MINIMAP_LAYER = ResourceLocation.fromNamespaceAndPath(MODID, "minimap");
    public static final ResourceLocation WAYPOINTS_LAYER = ResourceLocation.fromNamespaceAndPath(MODID, "waypoints");

    private static final boolean LOADED = DioramaCompat.SUPPORTED && Platform.isModLoaded(MODID);
    private static boolean broken;


    private DioramaUtil() {
    }

    public static boolean isLoaded() {
        return LOADED && !broken;
    }

    /** UI Diorama (миникарта, метки) глушится, сбор данных о мире остаётся. */
    /** Свой HUD Diorama скрыт (на Fabric — миксинами), пока атлас её заменяет. */
    public static boolean hidesDioramaUi() {
        return LOADED;
    }

    public static boolean isHiddenLayer(ResourceLocation layer) {
        return LOADED && (layer.equals(MINIMAP_LAYER) || layer.equals(WAYPOINTS_LAYER));
    }

    /** Начало клиентского тика: клавиши Diorama съедаются до их обработки. */
    public static void onClientTick() {
        if (!isLoaded()) return;
        try {
            DioramaCompat.consumeKeys();
        } catch (LinkageError | RuntimeException e) {
            fail(e);
        }
    }

    public static void onLoggingOut() {
        if (!isLoaded()) return;
        try {
            DioramaCompat.onLoggingOut();
        } catch (LinkageError | RuntimeException e) {
            fail(e);
        }
    }

    /**
     * Диорама измерения в текущий фреймбуфер: прямоугольник (x, y, width, height) GUI-пикселей
     * с центром в мировой точке (centerX, groundY, centerZ), scale GUI-пикселей на блок.
     * layer — {@link #SURFACE} или высота среза пещер ({@link #caveLayerFor}); turns — сторона взгляда
     * (0 — с юга на север, дальше по часовой).
     * @return false, если диорама сейчас недоступна.
     */
    public static boolean draw(GuiGraphics graphics, ResourceKey<Level> dimension, int layer, int x, int y, int width, int height,
                               double centerX, double centerZ, double groundY, double scale, int turns) {
        if (!isLoaded()) return false;
        try {
            return DioramaCompat.draw(graphics, dimension, layer, x, y, width, height, centerX, centerZ, groundY, scale, turns);
        } catch (LinkageError | RuntimeException e) {
            fail(e);
            return false;
        }
    }

    /** Срез пещер Diorama для высоты ног. */
    public static int caveLayerFor(double feetY) {
        if (!isLoaded()) return SURFACE;
        try {
            return DioramaCompat.caveLayerFor(feetY);
        } catch (LinkageError | RuntimeException e) {
            fail(e);
            return SURFACE;
        }
    }

    /** Диорама вместо плоских тайлов: мод есть и в настройках выбран стиль DIORAMA. */
    public static boolean isActive() {
        return isLoaded() && AtlasConfig.ATLAS_STYLE.get() == AtlasStyle.DIORAMA;
    }

    /** Синус наклона камеры Diorama: во столько раз картинка диорамы сжата по Z. */
    public static double pitchSin() {
        if (!isLoaded()) return 1;
        try {
            return DioramaCompat.pitchSin();
        } catch (LinkageError | RuntimeException e) {
            fail(e);
            return 1;
        }
    }

    /** Меняется, когда у Diorama появляются новые данные; занятость — тайлы ещё пекутся. */
    public static long dataVersion() {
        if (!isLoaded()) return 0;
        try {
            return DioramaCompat.dataVersion();
        } catch (LinkageError | RuntimeException e) {
            fail(e);
            return 0;
        }
    }

    public static boolean isBaking() {
        if (!isLoaded()) return false;
        try {
            return DioramaCompat.isBaking();
        } catch (LinkageError | RuntimeException e) {
            fail(e);
            return false;
        }
    }

    private static void fail(Throwable e) {
        if (broken) return;
        broken = true;
        AntiqueAtlasReborn.LOGGER.warn("Diorama compat disabled: this Diorama version is not supported", e);
    }
}
