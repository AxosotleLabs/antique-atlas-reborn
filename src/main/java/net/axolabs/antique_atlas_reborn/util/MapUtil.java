package net.axolabs.antique_atlas_reborn.util;

import net.axolabs.antique_atlas_reborn.api.AtlasAPI;
import net.axolabs.antique_atlas_reborn.register.MarkerRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
//? if >=1.20.5 {
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
//?} else {
/*import net.minecraft.world.level.saveddata.maps.MapDecoration;
*///?}
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class MapUtil {
    private static final String LABEL = "gui.antique_atlas_reborn.label.";

    // ключ — тип метки карты: с 1.20.5 MapDecorationType из реестра, в 1.20.1 — enum MapDecoration.Type
    private static Map<Object, Imported> mappings;


    private MapUtil() {
    }

    /**
     * Переносит метки (баннеры, деревни, сокровища, структуры) с заполненной карты в атлас.
     */
    public static void importFilledMapMarkers(Level level, ItemStack filledMap, int atlasId) {
        if (!(level instanceof ServerLevel sl)) return;
        if (!filledMap.is(Items.FILLED_MAP)) return;
        var map = MapItem.getSavedData(filledMap, sl);
        if (map == null) return;

        var scale = 1 << map.scale;
        for (var deco : map.getDecorations()) {
            //? if >=1.20.5 {
            var imported = getMapping(deco.type().value());
            int x = deco.x(), y = deco.y();
            //?} else {
            /*var imported = getMapping(deco.getType());
            int x = deco.getX(), y = deco.getY();
            *///?}
            if (imported == null) continue;

            var worldX = Mth.floor(map.centerX + (x - 0.5D) / 2.0D * scale);
            var worldZ = Mth.floor(map.centerZ + (y - 0.5D) / 2.0D * scale);
            AtlasAPI.getMarkerAPI().putMarker(level, true, atlasId, imported.marker(),
                    Component.translatable(LABEL + imported.label()), worldX, worldZ, imported.color());
        }
    }

    private static @Nullable Imported getMapping(Object type) {
        if (mappings == null) mappings = buildMappings();
        return mappings.get(type);
    }

    //? if >=1.20.5 {
    private static Map<Object, Imported> buildMappings() {
        var map = new IdentityHashMap<Object, Imported>();
        var point = MarkerRegistries.POINT.getId();
        var banners = List.of(
                MapDecorationTypes.WHITE_BANNER, MapDecorationTypes.ORANGE_BANNER, MapDecorationTypes.MAGENTA_BANNER,
                MapDecorationTypes.LIGHT_BLUE_BANNER, MapDecorationTypes.YELLOW_BANNER, MapDecorationTypes.LIME_BANNER,
                MapDecorationTypes.PINK_BANNER, MapDecorationTypes.GRAY_BANNER, MapDecorationTypes.LIGHT_GRAY_BANNER,
                MapDecorationTypes.CYAN_BANNER, MapDecorationTypes.PURPLE_BANNER, MapDecorationTypes.BLUE_BANNER,
                MapDecorationTypes.BROWN_BANNER, MapDecorationTypes.GREEN_BANNER, MapDecorationTypes.RED_BANNER,
                MapDecorationTypes.BLACK_BANNER);
        // порядок баннеров совпадает с DyeColor
        for (int i = 0; i < banners.size(); i++) {
            map.put(banners.get(i).value(), new Imported(point, "default", ColorUtil.dye(DyeColor.byId(i))));
        }

        var village = new Imported(MarkerRegistries.BED.getId(), "village", ColorUtil.dye(DyeColor.WHITE));
        for (var type : List.of(MapDecorationTypes.DESERT_VILLAGE, MapDecorationTypes.PLAINS_VILLAGE,
                MapDecorationTypes.SAVANNA_VILLAGE, MapDecorationTypes.SNOWY_VILLAGE, MapDecorationTypes.TAIGA_VILLAGE)) {
            map.put(type.value(), village);
        }

        var treasure = new Imported(MarkerRegistries.RED_X_SMALL.getId(), "treasure", ColorUtil.dye(DyeColor.RED));
        for (var type : List.of(MapDecorationTypes.TARGET_X, MapDecorationTypes.TARGET_POINT,
                MapDecorationTypes.RED_MARKER, MapDecorationTypes.BLUE_MARKER, MapDecorationTypes.RED_X)) {
            map.put(type.value(), treasure);
        }

        var tower = MarkerRegistries.TOWER.getId();
        var white = ColorUtil.dye(DyeColor.WHITE);
        map.put(MapDecorationTypes.WOODLAND_MANSION.value(), new Imported(tower, "woodland_mansion", white));
        map.put(MapDecorationTypes.OCEAN_MONUMENT.value(), new Imported(tower, "ocean_monument", white));
        map.put(MapDecorationTypes.JUNGLE_TEMPLE.value(), new Imported(tower, "jungle_temple", white));
        map.put(MapDecorationTypes.SWAMP_HUT.value(), new Imported(tower, "swamp_hut", white));
        map.put(MapDecorationTypes.TRIAL_CHAMBERS.value(), new Imported(tower, "trial_chambers", white));
        return map;
    }
    //?} else {
    /*private static Map<Object, Imported> buildMappings() {
        var map = new IdentityHashMap<Object, Imported>();
        var point = MarkerRegistries.POINT.getId();
        var banners = List.of(
                MapDecoration.Type.BANNER_WHITE, MapDecoration.Type.BANNER_ORANGE, MapDecoration.Type.BANNER_MAGENTA,
                MapDecoration.Type.BANNER_LIGHT_BLUE, MapDecoration.Type.BANNER_YELLOW, MapDecoration.Type.BANNER_LIME,
                MapDecoration.Type.BANNER_PINK, MapDecoration.Type.BANNER_GRAY, MapDecoration.Type.BANNER_LIGHT_GRAY,
                MapDecoration.Type.BANNER_CYAN, MapDecoration.Type.BANNER_PURPLE, MapDecoration.Type.BANNER_BLUE,
                MapDecoration.Type.BANNER_BROWN, MapDecoration.Type.BANNER_GREEN, MapDecoration.Type.BANNER_RED,
                MapDecoration.Type.BANNER_BLACK);
        for (int i = 0; i < banners.size(); i++) {
            map.put(banners.get(i), new Imported(point, "default", ColorUtil.dye(DyeColor.byId(i))));
        }
        // деревень и болотных хижин на картах 1.20.1 ещё нет
        var treasure = new Imported(MarkerRegistries.RED_X_SMALL.getId(), "treasure", ColorUtil.dye(DyeColor.RED));
        for (var type : List.of(MapDecoration.Type.TARGET_X, MapDecoration.Type.TARGET_POINT,
                MapDecoration.Type.RED_MARKER, MapDecoration.Type.BLUE_MARKER, MapDecoration.Type.RED_X)) {
            map.put(type, treasure);
        }
        var tower = MarkerRegistries.TOWER.getId();
        var white = ColorUtil.dye(DyeColor.WHITE);
        map.put(MapDecoration.Type.MANSION, new Imported(tower, "woodland_mansion", white));
        map.put(MapDecoration.Type.MONUMENT, new Imported(tower, "ocean_monument", white));
        return map;
    }
    *///?}

    private record Imported(ResourceLocation marker, String label, int color) {
    }
}
