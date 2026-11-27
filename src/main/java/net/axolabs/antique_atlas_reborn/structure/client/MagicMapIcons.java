package net.axolabs.antique_atlas_reborn.structure.client;

import com.google.gson.JsonElement;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.axolabs.antique_atlas_reborn.util.IdUtil;
import net.axolabs.antique_atlas_reborn.util.JsonReloadListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Иконки волшебного атласа из assets/&lt;ns&gt;/atlas/magic_map/&lt;structure&gt;.json: {@code {"icon": "<текстура>"}}.
 * Текстуры берутся у самого мода структуры (для TF — textures/map/decorations); если её нет
 * (мод не установлен), запись тихо пропускается.
 */
public class MagicMapIcons extends JsonReloadListener {
    private static final MagicMapIcons INSTANCE = new MagicMapIcons();

    private final Map<ResourceLocation, Icon> icons = new HashMap<>();


    private MagicMapIcons() {
        super("atlas/magic_map");
    }

    public static MagicMapIcons getInstance() {
        return INSTANCE;
    }

    public @Nullable MagicMarker resolve(StructureSummary summary) {
        var icon = icons.get(summary.structure());
        if (icon == null) return null;
        return new MagicMarker(summary.structure(), summary.chunkX(), summary.chunkZ(), icon.name(), icon.texture());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        icons.clear();
        for (var entry : prepared.entrySet()) {
            var structure = entry.getKey();
            try {
                var texture = IdUtil.parse(entry.getValue().getAsJsonObject().get("icon").getAsString());
                if (manager.getResource(texture).isEmpty()) {
                    AntiqueAtlasReborn.LOGGER.debug("Magic map icon {} for {} is missing, skipped", texture, structure);
                    continue;
                }
                var key = "structure.%s.%s".formatted(structure.getNamespace(), structure.getPath().replace('/', '.'));
                icons.put(structure, new Icon(texture, Component.translatableWithFallback(key, structure.toString())));
            } catch (Exception e) {
                AntiqueAtlasReborn.LOGGER.error("Error reading magic map icon {}", structure, e);
            }
        }
        StructureClientStorage.rebuild();
    }

    private record Icon(ResourceLocation texture, Component name) {
    }
}
