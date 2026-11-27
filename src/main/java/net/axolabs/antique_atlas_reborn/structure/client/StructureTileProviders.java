package net.axolabs.antique_atlas_reborn.structure.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.axolabs.antique_atlas_reborn.texture.BiomeTileProviders;
import net.axolabs.antique_atlas_reborn.texture.TileTexture;
import net.axolabs.antique_atlas_reborn.texture.TileTextures;
import net.axolabs.antique_atlas_reborn.util.IdUtil;
import net.axolabs.antique_atlas_reborn.util.JsonReloadListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Провайдеры тайлов и меток структур из assets/&lt;ns&gt;/atlas/structure — формат Antique Atlas 4.
 * Папка внутри задаёт, по чему ищется структура: start, type, tag, piece/type, piece/jigsaw/single, piece/jigsaw/feature.
 */
public class StructureTileProviders extends JsonReloadListener {
    private static final StructureTileProviders INSTANCE = new StructureTileProviders();

    private final Map<ProviderType, Map<ResourceLocation, StructureTileProvider>> tiles = new EnumMap<>(ProviderType.class);
    private final Map<ProviderType, Map<ResourceLocation, MarkerProvider>> markers = new EnumMap<>(ProviderType.class);


    private StructureTileProviders() {
        super("atlas/structure");
        for (var type : ProviderType.values()) {
            tiles.put(type, new HashMap<>());
            markers.put(type, new HashMap<>());
        }
    }

    public static StructureTileProviders getInstance() {
        return INSTANCE;
    }

    /** Строит тайлы и метку структуры. Тайлы кладутся с учётом приоритета уже лежащих. */
    public @Nullable StructureMarker resolve(StructureSummary summary, Long2ObjectMap<TileTexture> outTiles, Long2IntMap outPriorities) {
        var tileProvider = find(tiles, summary);
        if (tileProvider != null) tileProvider.apply(summary.box(), List.of(), outTiles, outPriorities);

        for (var piece : summary.pieces()) {
            var type = switch (piece.kind()) {
                case PIECE -> ProviderType.PIECE_TYPE;
                case JIGSAW_SINGLE -> ProviderType.JIGSAW_SINGLE;
                case JIGSAW_FEATURE -> ProviderType.JIGSAW_FEATURE;
            };
            var provider = tiles.get(type).get(piece.id());
            if (provider != null) provider.apply(piece.box(), piece.junctions(), outTiles, outPriorities);
        }

        var marker = findMarker(summary);
        if (marker == null) return null;
        var name = marker.provider.tooltips() ? Component.translatable(marker.type.translation(marker.id)) : null;
        return new StructureMarker(summary.structure(), summary.chunkX(), summary.chunkZ(), name, marker.provider.texture());
    }

    private @Nullable StructureTileProvider find(Map<ProviderType, Map<ResourceLocation, StructureTileProvider>> maps, StructureSummary summary) {
        var provider = maps.get(ProviderType.START).get(summary.structure());
        if (provider != null) return provider;
        if (summary.type() != null) {
            provider = maps.get(ProviderType.TYPE).get(summary.type());
            if (provider != null) return provider;
        }
        var byTag = maps.get(ProviderType.TAG);
        for (var tag : summary.tags()) {
            provider = byTag.get(tag);
            if (provider != null) return provider;
        }
        return null;
    }

    private @Nullable FoundMarker findMarker(StructureSummary summary) {
        var provider = markers.get(ProviderType.START).get(summary.structure());
        if (provider != null) return new FoundMarker(ProviderType.START, summary.structure(), provider);
        if (summary.type() != null) {
            provider = markers.get(ProviderType.TYPE).get(summary.type());
            if (provider != null) return new FoundMarker(ProviderType.TYPE, summary.type(), provider);
        }
        var byTag = markers.get(ProviderType.TAG);
        for (var tag : summary.tags()) {
            provider = byTag.get(tag);
            if (provider != null) return new FoundMarker(ProviderType.TAG, tag, provider);
        }
        return null;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        tiles.values().forEach(Map::clear);
        markers.values().forEach(Map::clear);

        var textures = TileTextures.getInstance().getTextures();
        var unusedTextures = new HashSet<TileTexture>();
        for (var texture : textures.values()) {
            if (texture.displayId().startsWith("structure")) unusedTextures.add(texture);
        }
        var markerTextures = new HashMap<ResourceLocation, StructureMarkerTexture>();

        for (var entry : prepared.entrySet()) {
            var fileId = entry.getKey();
            var type = ProviderType.byPath(fileId.getPath());
            if (type == null) continue;
            var id = fileId.withPath(p -> p.substring(type.prefix().length()));
            try {
                var json = entry.getValue().getAsJsonObject();
                if (json.has("textures")) {
                    var priority = json.has("priority") ? json.get("priority").getAsInt() : StructureTileProvider.DEFAULT_PRIORITY;
                    var provider = new StructureTileProvider(id, priority, parseMatchers(textures, json.get("textures")));
                    provider.matchers().values().forEach(variants -> {
                        for (var texture : variants) unusedTextures.remove(texture);
                    });
                    tiles.get(type).put(id, provider);
                }
                if (json.has("markers")) {
                    var markerId = IdUtil.parse(json.get("markers").getAsString());
                    var texture = markerTextures.computeIfAbsent(markerId, m -> StructureMarkerTexture.load(manager, m));
                    if (texture == null) throw new IllegalStateException("Marker texture %s does not exist!".formatted(markerId));
                    var tooltips = !json.has("tooltips") || json.get("tooltips").getAsBoolean();
                    markers.get(type).put(id, new MarkerProvider(texture, tooltips));
                }
            } catch (Exception e) {
                AntiqueAtlasReborn.LOGGER.error("Error reading structure tile provider {}", fileId, e);
            }
        }

        if (TileTextures.isLoggingEnabled()) {
            for (var texture : unusedTextures) {
                AntiqueAtlasReborn.LOGGER.warn("Tile texture {} isn't referenced by any structure tile provider", texture.displayId());
            }
        }

        StructureClientStorage.rebuild();
    }

    private static Map<ChunkMatcher, TileTexture[]> parseMatchers(Map<ResourceLocation, TileTexture> textures, JsonElement json) {
        var matchers = new EnumMap<ChunkMatcher, TileTexture[]>(ChunkMatcher.class);
        var plain = BiomeTileProviders.resolveTextureJson(textures, json);
        if (plain != null) {
            matchers.put(ChunkMatcher.CENTER, plain.toArray(TileTexture[]::new));
            return matchers;
        }

        var object = json.getAsJsonObject();
        for (var key : object.keySet()) {
            var matcher = ChunkMatcher.byId(key);
            if (matcher == null) throw new IllegalStateException("Matcher %s does not exist!".formatted(key));
            var variants = BiomeTileProviders.resolveTextureJson(textures, object.get(key));
            if (variants == null || variants.isEmpty()) throw new IllegalStateException("Malformed object %s in textures object!".formatted(key));
            matchers.put(matcher, variants.toArray(TileTexture[]::new));
        }
        if (matchers.isEmpty()) throw new IllegalStateException("No matcher keys were found in the textures object!");
        return matchers;
    }

    public enum ProviderType {
        START("start"),
        TAG("tag"),
        TYPE("type"),
        PIECE_TYPE("piece/type"),
        JIGSAW_SINGLE("piece/jigsaw/single"),
        JIGSAW_FEATURE("piece/jigsaw/feature");

        private final String id;


        ProviderType(String id) {
            this.id = id;
        }

        public static @Nullable ProviderType byPath(String path) {
            for (var type : values()) {
                if (path.startsWith(type.prefix())) return type;
            }
            return null;
        }

        public String getId() {
            return id;
        }

        public String prefix() {
            return id + "/";
        }

        public String translation(ResourceLocation structure) {
            return "structure.%s.%s".formatted(id.replace('/', '.'), structure.toString().replace(':', '.'));
        }
    }

    public record MarkerProvider(StructureMarkerTexture texture, boolean tooltips) {
    }

    private record FoundMarker(ProviderType type, ResourceLocation id, MarkerProvider provider) {
    }
}
