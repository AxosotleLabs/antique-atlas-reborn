package net.axolabs.antique_atlas_reborn.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.platform.Platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Конфиг мода — config/antique_atlas_reborn.json, один файл на клиенте и на сервере.
 * Ручная правка файла подхватывается на лету (проверка раз в секунду). Новая опция — одна строка ниже.
 * Серверные секции (gameplay, performance) действуют там, где идёт мир: в одиночной игре — у клиента.
 */
public final class AtlasConfig {
    public static final String FILE_NAME = AntiqueAtlasReborn.MODID + ".json";
    private static final long CHECK_EVERY_MS = 1000;
    private static final List<ConfigOption<?>> OPTIONS = new ArrayList<>();

    //GAMEPLAY
    public static final ConfigOption.BoolOption DO_SAVE_BROWSING_POS = bool("gameplay", "doSaveBrowsingPos", true);
    public static final ConfigOption.IntOption STRUCTURE_DISCOVERY_RADIUS = range("gameplay", "structureDiscoveryRadius", 48, 8, 256);
    public static final ConfigOption.BoolOption DO_MAP_CAVES = bool("gameplay", "doMapCaves", true);

    //PERFORMANCE
    public static final ConfigOption.IntOption SCAN_RADIUS = range("performance", "scanRadius", 11, 1, 100);
    public static final ConfigOption.IntOption CAVE_SCAN_RADIUS = range("performance", "caveScanRadius", 2, 1, 16);
    public static final ConfigOption.DoubleOption NEW_SCAN_INTERVAL = range("performance", "newScanInterval", 1.0, 0.1, 60.0);
    public static final ConfigOption.BoolOption DO_RESCAN = bool("performance", "doRescan", true);
    public static final ConfigOption.IntOption RESCAN_RATE = range("performance", "rescanRate", 30, 1, 1000);
    public static final ConfigOption.IntOption MARKER_LIMIT = range("performance", "markerLimit", 1024, 0, Integer.MAX_VALUE);
    public static final ConfigOption.BoolOption DO_SCAN_PONDS = bool("performance", "doScanPonds", true);
    public static final ConfigOption.BoolOption DO_SCAN_RAVINES = bool("performance", "doScanRavines", true);

    //INTERFACE (CLIENT)
    public static final ConfigOption.DoubleOption DEFAULT_SCALE = range("userInterface", "defaultScale", 0.5, 0.001953125, 16.0);
    public static final ConfigOption.DoubleOption MIN_SCALE = range("userInterface", "minScale", 1.0 / 32.0, 0.001953125, 16.0);
    public static final ConfigOption.DoubleOption MAX_SCALE = range("userInterface", "maxScale", 4.0, 0.001953125, 16.0);
    public static final ConfigOption.BoolOption DO_REVERSE_WHEEL_ZOOM = bool("userInterface", "doReverseWheelZoom", false);

    //APPEARANCE (CLIENT)
    public static final ConfigOption.IntOption TILE_SIZE = range("appearance", "tileSize", 8, 1, 64);
    public static final ConfigOption.IntOption PLAYER_ICON_WIDTH = range("appearance", "playerIconWidth", 14, 0, 100);
    public static final ConfigOption.IntOption PLAYER_ICON_HEIGHT = range("appearance", "playerIconHeight", 16, 0, 100);
    public static final ConfigOption.EnumOption<AtlasStyle> ATLAS_STYLE = choice("appearance", "atlasStyle", AtlasStyle.DIORAMA);
    public static final ConfigOption.IntOption DIORAMA_TURNS = range("appearance", "dioramaTurns", 0, 0, 3);

    //MINIMAP (CLIENT)
    public static final int MINIMAP_MIN_ZOOM = -4;
    public static final int MINIMAP_MAX_ZOOM = 2;
    public static final ConfigOption.BoolOption MINIMAP_ENABLED = bool("minimap", "enabled", true);
    public static final ConfigOption.EnumOption<MinimapPosition> MINIMAP_POSITION = choice("minimap", "position", MinimapPosition.TOP_RIGHT);
    public static final ConfigOption.IntOption MINIMAP_OFFSET_X = range("minimap", "offsetX", 4, 0, 4096);
    public static final ConfigOption.IntOption MINIMAP_OFFSET_Y = range("minimap", "offsetY", 6, 0, 4096);
    public static final ConfigOption.IntOption MINIMAP_SIZE = range("minimap", "size", 96, 48, 256);
    public static final ConfigOption.EnumOption<MinimapShape> MINIMAP_SHAPE = choice("minimap", "shape", MinimapShape.CIRCLE);
    public static final ConfigOption.IntOption MINIMAP_ZOOM = range("minimap", "zoom", -1, MINIMAP_MIN_ZOOM, MINIMAP_MAX_ZOOM);
    public static final ConfigOption.BoolOption MINIMAP_SHOW_MARKERS = bool("minimap", "showMarkers", true);
    public static final ConfigOption.BoolOption MINIMAP_SHOW_STRUCTURES = bool("minimap", "showStructures", true);
    public static final ConfigOption.BoolOption MINIMAP_SHOW_COORDINATES = bool("minimap", "showCoordinates", false);
    public static final ConfigOption.DoubleOption MINIMAP_OPACITY = range("minimap", "opacity", 1.0, 0.1, 1.0);

    //DEBUG (CLIENT)
    public static final ConfigOption.BoolOption RESOURCE_PACK_LOGGING = bool("debug", "resourcePackLogging", false);

    private static volatile long lastCheck;
    private static long lastModified = Long.MIN_VALUE;


    private AtlasConfig() {
    }

    /** Все опции в порядке объявления — по ним строится экран настроек. */
    public static List<ConfigOption<?>> options() {
        return Collections.unmodifiableList(OPTIONS);
    }

    public static Path path() {
        return Platform.getConfigDir().resolve(FILE_NAME);
    }

    /** Перечитывает файл, если он изменился; нет файла — создаёт (перенося старые .toml). */
    public static void refresh() {
        var now = System.currentTimeMillis();
        if (now - lastCheck < CHECK_EVERY_MS) return;
        synchronized (AtlasConfig.class) {
            if (now - lastCheck < CHECK_EVERY_MS) return;
            lastCheck = now;
            var path = path();
            try {
                if (!Files.exists(path)) {
                    var imported = TomlImport.read(Platform.getConfigDir());
                    load(imported);
                    write(path);
                    if (imported.size() > 0) AntiqueAtlasReborn.LOGGER.info("Imported old .toml config into {}", path);
                    return;
                }
                var modified = Files.getLastModifiedTime(path).toMillis();
                if (modified == lastModified) return;
                lastModified = modified;
                JsonObject root;
                try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    root = JsonParser.parseReader(reader).getAsJsonObject();
                } catch (RuntimeException e) {
                    AntiqueAtlasReborn.LOGGER.warn("Invalid {}, keeping current values: {}", path, e.getMessage());
                    return;
                }
                if (!load(root)) write(path);
            } catch (IOException e) {
                AntiqueAtlasReborn.LOGGER.warn("Cannot access {}: {}", path, e.toString());
            }
        }
    }

    /** Пишет текущие значения в файл. */
    public static void save() {
        synchronized (AtlasConfig.class) {
            try {
                write(path());
            } catch (IOException e) {
                AntiqueAtlasReborn.LOGGER.warn("Cannot save {}: {}", path(), e.toString());
            }
        }
    }

    // false — чего-то не было или значение исправлено: файл стоит переписать
    private static boolean load(JsonObject root) {
        var complete = true;
        for (var option : OPTIONS) {
            var section = root.get(option.section());
            var json = section != null && section.isJsonObject() ? section.getAsJsonObject().get(option.key()) : null;
            complete &= option.load(json);
        }
        return complete;
    }

    private static void write(Path path) throws IOException {
        var root = new JsonObject();
        for (var option : OPTIONS) {
            if (!root.has(option.section())) root.add(option.section(), new JsonObject());
            root.getAsJsonObject(option.section()).add(option.key(), option.write());
        }
        Files.createDirectories(path.getParent());
        Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(root), StandardCharsets.UTF_8);
        lastModified = Files.getLastModifiedTime(path).toMillis();
    }

    private static <T extends ConfigOption<?>> T add(T option) {
        OPTIONS.add(option);
        return option;
    }

    private static ConfigOption.BoolOption bool(String section, String key, boolean defaultValue) {
        return add(new ConfigOption.BoolOption(section, key, defaultValue));
    }

    private static ConfigOption.IntOption range(String section, String key, int defaultValue, int min, int max) {
        return add(new ConfigOption.IntOption(section, key, defaultValue, min, max));
    }

    private static ConfigOption.DoubleOption range(String section, String key, double defaultValue, double min, double max) {
        return add(new ConfigOption.DoubleOption(section, key, defaultValue, min, max));
    }

    private static <E extends Enum<E>> ConfigOption.EnumOption<E> choice(String section, String key, E defaultValue) {
        return add(new ConfigOption.EnumOption<>(section, key, defaultValue));
    }
}
