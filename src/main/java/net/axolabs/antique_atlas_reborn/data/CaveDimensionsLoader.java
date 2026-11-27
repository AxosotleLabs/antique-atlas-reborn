package net.axolabs.antique_atlas_reborn.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Измерения со слоем пещер из датапаков: {@code data/<ns>/antique_atlas_reborn/cave_dimensions.json},
 * формат как у тегов — {@code {"replace": false, "values": ["minecraft:overworld"]}}.
 * Файлы всех неймспейсов и паков объединяются; {@code replace: true} сбрасывает всё, что было накоплено
 * до этого файла (в порядке неймспейсов, внутри неймспейса — в порядке паков).
 * Неизвестные измерения не ошибка: ключ просто никогда не совпадёт.
 */
public class CaveDimensionsLoader extends SimplePreparableReloadListener<Set<ResourceKey<Level>>> {
    private static final String DIRECTORY = AntiqueAtlasReborn.MODID;
    private static final String FILE = DIRECTORY + "/cave_dimensions.json";


    @Override
    protected Set<ResourceKey<Level>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        var dimensions = new LinkedHashSet<ResourceKey<Level>>();
        var stacks = manager.listResourceStacks(DIRECTORY, id -> id.getPath().equals(FILE));
        for (var entry : stacks.entrySet()) {
            for (var resource : entry.getValue()) {
                try (var reader = resource.openAsReader()) {
                    read(JsonParser.parseReader(reader).getAsJsonObject(), dimensions, entry.getKey(), resource.sourcePackId());
                } catch (Exception e) {
                    AntiqueAtlasReborn.LOGGER.error("Не удалось прочитать {} из пака {}", entry.getKey(), resource.sourcePackId(), e);
                }
            }
        }
        return dimensions;
    }

    @Override
    protected void apply(Set<ResourceKey<Level>> dimensions, ResourceManager manager, ProfilerFiller profiler) {
        CaveLayers.setServerDimensions(dimensions);
        AntiqueAtlasReborn.LOGGER.info("Слой пещер у измерений: {}", dimensions);
    }

    private static void read(JsonObject json, Set<ResourceKey<Level>> out, ResourceLocation file, String pack) {
        if (GsonHelper.getAsBoolean(json, "replace", false)) out.clear();
        var values = GsonHelper.getAsJsonArray(json, "values");
        for (var value : values) {
            var id = ResourceLocation.tryParse(GsonHelper.convertToString(value, "value"));
            if (id == null) {
                AntiqueAtlasReborn.LOGGER.warn("Неверный id измерения {} в {} (пак {})", value, file, pack);
                continue;
            }
            out.add(ResourceKey.create(Registries.DIMENSION, id));
        }
    }
}
