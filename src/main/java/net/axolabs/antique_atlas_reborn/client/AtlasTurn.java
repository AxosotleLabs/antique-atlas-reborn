package net.axolabs.antique_atlas_reborn.client;

import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;

/**
 * Сторона, с которой смотрит диорама атласа: 0 — с юга на север, дальше по часовой (восток, юг, запад).
 * Повороты те же, что у Diorama (Facing): мировая точка (x, z) на странице — (u, w), u вправо, w вниз.
 * Плоские тайлы, метки и клики поворачиваются вместе с диорамой; без диорамы атлас всегда смотрит на север.
 */
public final class AtlasTurn {
    public static final int TURNS = 4;


    private AtlasTurn() {
    }

    /** Поворот атласа сейчас: из настройки, если атлас рисуется диорамой, иначе 0. */
    public static int get() {
        return DioramaUtil.isActive() ? Math.floorMod(AtlasConfig.DIORAMA_TURNS.get(), TURNS) : 0;
    }

    /** Следующая сторона по часовой; сохраняется в настройки. */
    public static int next() {
        var turns = (Math.floorMod(AtlasConfig.DIORAMA_TURNS.get(), TURNS) + 1) % TURNS;
        AtlasConfig.DIORAMA_TURNS.set(turns);
        AtlasConfig.DIORAMA_TURNS.save();
        return turns;
    }

    public static double u(int turns, double x, double z) {
        return switch (turns) {
            case 1 -> z;
            case 2 -> -x;
            case 3 -> -z;
            default -> x;
        };
    }

    public static double w(int turns, double x, double z) {
        return switch (turns) {
            case 1 -> -x;
            case 2 -> -z;
            case 3 -> x;
            default -> z;
        };
    }

    /** Обратный поворот: мировой X по точке страницы (u, w). */
    public static double x(int turns, double u, double w) {
        return u(inverse(turns), u, w);
    }

    public static double z(int turns, double u, double w) {
        return w(inverse(turns), u, w);
    }

    /** Угол поворота страницы в градусах GUI (положительный — по часовой). */
    public static float degrees(int turns) {
        return -90f * turns;
    }

    private static int inverse(int turns) {
        return (TURNS - turns) % TURNS;
    }
}
