package net.axolabs.antique_atlas_reborn.texture;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.util.JsonReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Алиасы биомов из atlas/biome/compat: чужой биом рисуется текстурами целевого.
 */
public class BiomeCompatAliases extends JsonReloadListener {
    private static final BiomeCompatAliases INSTANCE = new BiomeCompatAliases();

    private final Map<ResourceLocation, ResourceLocation> aliasToTarget = new HashMap<>();


    private BiomeCompatAliases() {
        super("atlas/biome/compat");
    }

    public static BiomeCompatAliases getInstance() {
        return INSTANCE;
    }

    public @Nullable ResourceLocation remap(ResourceLocation id) {
        return aliasToTarget.get(id);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        aliasToTarget.clear();

        for (var entry : prepared.entrySet()) {
            var fileId = entry.getKey();
            try {
                var root = entry.getValue();
                if (root.isJsonObject()) {
                    parseObject(fileId, root.getAsJsonObject());
                } else if (root.isJsonArray()) {
                    for (var element : root.getAsJsonArray()) {
                        if (element.isJsonObject()) parseObject(fileId, element.getAsJsonObject());
                        else warn("Compat {} has non-object element, skipping: {}", fileId, element);
                    }
                } else {
                    warn("Compat {} is neither object nor array, skipping", fileId);
                }
            } catch (Exception e) {
                AntiqueAtlasReborn.LOGGER.error("Error in biome compat {}", fileId, e);
            }
        }
        BiomeTileProviders.getInstance().invalidateCache();
    }

    private void parseObject(ResourceLocation fileId, JsonObject obj) {
        // {"map": {"twilightforest:dark_forest": "minecraft:forest"}}
        if (obj.has("map") && obj.get("map").isJsonObject()) {
            for (var e : obj.getAsJsonObject("map").entrySet()) addAlias(fileId, e.getKey(), e.getValue().getAsString());
            return;
        }

        // {"target": "...", "aliases": ["...", "..."]}; опечатки оставлены для совместимости со старыми паками
        var targetKey = firstKey(obj, "target", "default", "defoult");
        var listKey = firstKey(obj, "aliases", "compat", "comopat");
        if (targetKey == null || listKey == null || !obj.get(listKey).isJsonArray()) {
            warn("Compat {}: missing 'target' or 'aliases', skipping object", fileId);
            return;
        }

        var target = obj.getAsJsonPrimitive(targetKey).getAsString();
        for (var element : obj.getAsJsonArray(listKey)) addAlias(fileId, element.getAsString(), target);
    }

    private void addAlias(ResourceLocation fileId, String aliasStr, String targetStr) {
        var alias = ResourceLocation.tryParse(aliasStr);
        var target = ResourceLocation.tryParse(targetStr);
        if (alias == null || target == null) {
            warn("Compat {} has invalid ids: {} -> {}", fileId, aliasStr, targetStr);
            return;
        }
        var prev = aliasToTarget.put(alias, target);
        if (prev != null && !prev.equals(target)) warn("Compat {} overrides mapping {} -> {} with {}", fileId, alias, prev, target);
    }

    private static @Nullable String firstKey(JsonObject obj, String... keys) {
        for (var key : keys) {
            if (obj.has(key)) return key;
        }
        return null;
    }

    private static void warn(String message, Object... args) {
        if (TileTextures.isLoggingEnabled()) AntiqueAtlasReborn.LOGGER.warn(message, args);
    }
}
