package net.axolabs.antique_atlas_reborn.compat;

import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Заглушка для узлов без компата Diorama (diorama_dependency пуст): тот же API, что у compat/DioramaCompat,
 * {@link #SUPPORTED} = false — DioramaUtil считает Diorama не установленной и сюда не заходит.
 * Заглушки не проходят через Stonecutter, поэтому GUI-контекст тут просто Object (GuiGraphics / GuiGraphicsExtractor).
 */
public final class DioramaCompat {
    public static final boolean SUPPORTED = false;


    private DioramaCompat() {
    }

    public static boolean draw(Object graphics, ResourceKey<Level> dimension, int layer, int x, int y, int width, int height,
                               double centerX, double centerZ, double groundY, double scale, int turns) {
        return false;
    }

    public static int caveLayerFor(double feetY) {
        return DioramaUtil.SURFACE;
    }

    public static double pitchSin() {
        return 1;
    }

    public static long dataVersion() {
        return 0;
    }

    public static boolean isBaking() {
        return false;
    }

    public static void consumeKeys() {
    }

    public static void onLoggingOut() {
    }
}
