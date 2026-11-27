package net.axolabs.antique_atlas_reborn.compat;

import dev.diorama.DioramaClient;
import dev.diorama.Facing;
import dev.diorama.MapSession;
import dev.diorama.Maps;
import dev.diorama.Projection;
import dev.diorama.ServerRules;
import dev.diorama.render.MapLevel;
import dev.diorama.render.MapViewport;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Вся работа с Diorama. Грузится только если Diorama установлен — вызывать через {@link DioramaUtil}.
 * <p>
 * Свой UI Diorama выключается: слои HUD отменяются (NeoForge — событием слоя, Fabric — миксином на их HUD),
 * клики их клавиш съедаются до их тика.
 * Сбор данных (их {@code MapSession}) не трогаем — из него рисуется диорама в атласе и на миникарте.
 * Карты других измерений Diorama читает с диска ({@code MapLevel.saved}), как её собственный экран карты:
 * у них есть только вид сверху, срезов пещер Diorama для них не хранит.
 */
public final class DioramaCompat {
    /** На этом узле компат собран (на узлах без Diorama — заглушка src/stub/nodiorama с false). */
    public static final boolean SUPPORTED = true;
    // чуть меньше 1: при непрозрачности 1 Diorama заливает фон под тайлами
    private static final float OPACITY = 0.999f;

    private static @Nullable MapViewport viewport;
    /** Карта, нарисованная последней: по ней версия данных и «ещё печётся». */
    private static @Nullable MapLevel shown;
    // карта другого измерения с диска
    private static @Nullable MapLevel otherMap;
    private static @Nullable Path otherFolder;


    private DioramaCompat() {
    }

    public static boolean draw(GuiGraphics graphics, ResourceKey<Level> dimension, int layer, int x, int y, int width, int height,
                               double centerX, double centerZ, double groundY, double scale, int turns) {
        var map = mapOf(dimension, layer);
        if (map == null) return false;
        // сторону выбирает атлас (закладка поворота), миникарта и книга в руке — всегда с юга на север.
        // Смена стороны — их MapSession.turn: Diorama перепекает тайлы под новую сторону
        var facing = Facing.NORTH.next(turns);
        if (Projection.facing() != facing) MapSession.turn(facing.turns - Projection.facing().turns);
        if (Projection.facing() != facing) return false;

        if (viewport == null) viewport = new MapViewport();
        viewport.opacity(OPACITY);
        // всегда день: страница умножается на диораму, ночью она была бы чёрной
        viewport.night(0);
        // облака над неизвестным не нужны: неразведанное закрывает маска атласа
        MapViewport.hideFogForTests(true);
        var centerU = Projection.u(centerX, centerZ);
        var centerV = Projection.v(centerX, groundY, centerZ);
        viewport.draw(graphics, map, new MapViewport.View(x, y, width, height, centerU, centerV, scale, layer));
        shown = map;
        return true;
    }

    /** Срез пещер Diorama для высоты ног — тот же, что выбрала бы их карта. */
    public static int caveLayerFor(double feetY) {
        return MapSession.caveLayerFor(feetY);
    }

    public static double pitchSin() {
        return Projection.sin();
    }

    public static long dataVersion() {
        return shown == null ? 0 : shown.coverageVersion();
    }

    public static boolean isBaking() {
        return shown != null && shown.bakingCount() > 0;
    }

    /** Карта Diorama измерения: текущего — живая, другого — сохранённая на диске (только вид сверху). */
    private static @Nullable MapLevel mapOf(ResourceKey<Level> dimension, int layer) {
        var session = MapSession.get();
        var level = Minecraft.getInstance().level;
        if (session == null || level == null) return null;
        if (layer != DioramaUtil.SURFACE && !ServerRules.caveMapsAllowed()) return null;
        if (level.dimension().equals(dimension)) return session.map();
        if (layer != DioramaUtil.SURFACE) return null;

        var id = dimension.location().toString();
        var maps = Maps.get();
        if (maps == null || ServerRules.mapOff(id)) return null;
        var folder = maps.tileFolder(id, maps.active(id));
        if (!folder.equals(otherFolder) && !Files.isDirectory(folder)) return null;
        if (otherMap == null || !folder.equals(otherFolder)) {
            closeOtherMap();
            otherMap = MapLevel.saved(folder);
            otherFolder = folder;
        }
        otherMap.setFogOfWar(ServerRules.fogOfWar(Level.NETHER.equals(dimension), otherMap.roofless()));
        return otherMap;
    }

    private static void closeOtherMap() {
        if (otherMap != null) otherMap.close();
        if (shown == otherMap) shown = null;
        otherMap = null;
        otherFolder = null;
    }

    /** До тика Diorama: их клавиши не должны срабатывать. */
    public static void consumeKeys() {
        for (var key : DioramaClient.KEY_MAPPINGS) {
            while (key.consumeClick()) ;
        }
    }

    public static void onLoggingOut() {
        closeOtherMap();
        shown = null;
    }
}
