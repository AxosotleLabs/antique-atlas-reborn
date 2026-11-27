package net.axolabs.antique_atlas_reborn.texture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.util.CodecUtil;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.4 {
/*import net.minecraft.server.packs.metadata.MetadataSectionType;
*///?} else {
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
//?}
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public class TileTextures extends SimplePreparableReloadListener<Map<ResourceLocation, TileTextures.TileTextureMeta>> {
    private static final TileTextures INSTANCE = new TileTextures();
    private static final String DIRECTORY = "textures/atlas/tile";

    private final Map<ResourceLocation, TileTexture> textures = new HashMap<>();


    private TileTextures() {
    }

    public static TileTextures getInstance() {
        return INSTANCE;
    }

    /**
     * Флаг подробных логов ресурспаков (конфиг resourcePackLogging).
     */
    public static boolean isLoggingEnabled() {
        return AtlasConfig.RESOURCE_PACK_LOGGING.get();
    }

    public Map<ResourceLocation, TileTexture> getTextures() {
        return textures;
    }

    @Override
    protected Map<ResourceLocation, TileTextureMeta> prepare(ResourceManager manager, ProfilerFiller profiler) {
        var textureMeta = new HashMap<ResourceLocation, TileTextureMeta>();
        var resources = manager.listResources(DIRECTORY, location -> location.getPath().endsWith(".png"));

        for (var entry : resources.entrySet()) {
            var key = entry.getKey();
            var path = key.getPath();
            var id = ResourceLocation.fromNamespaceAndPath(key.getNamespace(), path.substring(DIRECTORY.length() + 1, path.length() - ".png".length()));
            try {
                var metadata = entry.getValue().metadata().getSection(TileTextureMeta.METADATA);
                textureMeta.put(id, metadata.orElseGet(TileTextureMeta::createDefault));
            } catch (IOException e) {
                AntiqueAtlasReborn.LOGGER.error("Failed to read tile texture metadata for {}", key, e);
                textureMeta.put(id, TileTextureMeta.createDefault());
            }
        }
        return textureMeta;
    }

    @Override
    protected void apply(Map<ResourceLocation, TileTextureMeta> prepared, ResourceManager manager, ProfilerFiller profiler) {
        var log = isLoggingEnabled();
        if (log) prepared.forEach((id, meta) -> meta.warnMissing(id, prepared.keySet()));

        prepared.entrySet().removeIf(e -> {
            var parent = e.getValue().parent;
            if (parent.isEmpty() || prepared.containsKey(parent.get())) return false;
            AntiqueAtlasReborn.LOGGER.error("Tile texture {} has invalid parent {}", e.getKey(), parent.get());
            return true;
        });

        prepared.forEach((id, meta) -> {
            var parent = meta.parent.map(prepared::get);
            // защита от циклов parent
            for (int depth = 0; parent.isPresent() && depth < prepared.size(); depth++) {
                meta.inheritFromAncestor(parent.get());
                parent = parent.get().parent.map(prepared::get);
            }
        });

        var textureTags = new HashMap<ResourceLocation, Set<ResourceLocation>>();
        prepared.forEach((id, meta) -> meta.tags.forEach(tag -> textureTags.computeIfAbsent(tag, t -> new HashSet<>()).add(id)));
        prepared.forEach((id, meta) -> meta.substituteTags(id, textureTags, log));
        prepared.forEach((id, meta) -> meta.applyTilesToThis(id, prepared, log));

        var builders = new HashMap<ResourceLocation, TileTexture.Builder>();
        prepared.forEach((id, meta) -> builders.put(id, meta.toBuilder(id)));

        textures.clear();
        builders.forEach((id, builder) -> textures.put(id, TileTexture.empty(id, builder.innerBorder())));
        builders.values().forEach(builder -> builder.build(textures));
        BiomeTileProviders.getInstance().invalidateCache();
    }

    public static final class TileTextureMeta {
        private static final Codec<Set<ExtraCodecs.TagOrElementLocation>> REFS = CodecUtil.set(ExtraCodecs.TAG_OR_ELEMENT_ID);

        public static final Codec<TileTextureMeta> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("parent").forGetter(TileTextureMeta::parent),
                CodecUtil.ofEnum(BorderType.class).optionalFieldOf("borderType").forGetter(TileTextureMeta::borderType),
                CodecUtil.set(ResourceLocation.CODEC).fieldOf("tags").orElseGet(HashSet::new).forGetter(TileTextureMeta::tags),
                REFS.fieldOf("tilesTo").orElseGet(HashSet::new).forGetter(TileTextureMeta::tilesTo),
                REFS.fieldOf("tilesToHorizontal").orElseGet(HashSet::new).forGetter(TileTextureMeta::tilesToHorizontal),
                REFS.fieldOf("tilesToVertical").orElseGet(HashSet::new).forGetter(TileTextureMeta::tilesToVertical),
                REFS.fieldOf("tilesToThis").orElseGet(HashSet::new).forGetter(TileTextureMeta::tilesToThis),
                REFS.fieldOf("tilesToThisHorizontal").orElseGet(HashSet::new).forGetter(TileTextureMeta::tilesToThisHorizontal),
                REFS.fieldOf("tilesToThisVertical").orElseGet(HashSet::new).forGetter(TileTextureMeta::tilesToThisVertical)
        ).apply(instance, TileTextureMeta::new));

        //? if >=1.21.4 {
        /*public static final MetadataSectionType<TileTextureMeta> METADATA = CodecUtil.metadataSection(CODEC, AntiqueAtlasReborn.prefix("tiling"));
        *///?} else {
        public static final MetadataSectionSerializer<TileTextureMeta> METADATA = CodecUtil.metadataSection(CODEC, AntiqueAtlasReborn.prefix("tiling"));
        //?}

        private final Optional<ResourceLocation> parent;
        private Optional<BorderType> borderType;
        private final Set<ResourceLocation> tags;
        private final Set<ExtraCodecs.TagOrElementLocation> tilesTo;
        private final Set<ExtraCodecs.TagOrElementLocation> tilesToHorizontal;
        private final Set<ExtraCodecs.TagOrElementLocation> tilesToVertical;
        private final Set<ExtraCodecs.TagOrElementLocation> tilesToThis;
        private final Set<ExtraCodecs.TagOrElementLocation> tilesToThisHorizontal;
        private final Set<ExtraCodecs.TagOrElementLocation> tilesToThisVertical;


        public TileTextureMeta(Optional<ResourceLocation> parent, Optional<BorderType> borderType, Set<ResourceLocation> tags,
                               Set<ExtraCodecs.TagOrElementLocation> tilesTo, Set<ExtraCodecs.TagOrElementLocation> tilesToHorizontal,
                               Set<ExtraCodecs.TagOrElementLocation> tilesToVertical, Set<ExtraCodecs.TagOrElementLocation> tilesToThis,
                               Set<ExtraCodecs.TagOrElementLocation> tilesToThisHorizontal, Set<ExtraCodecs.TagOrElementLocation> tilesToThisVertical) {
            this.parent = parent;
            this.borderType = borderType;
            this.tags = tags;
            this.tilesTo = tilesTo;
            this.tilesToHorizontal = tilesToHorizontal;
            this.tilesToVertical = tilesToVertical;
            this.tilesToThis = tilesToThis;
            this.tilesToThisHorizontal = tilesToThisHorizontal;
            this.tilesToThisVertical = tilesToThisVertical;
        }

        /**
         * Новый изменяемый экземпляр: общий иммутабельный DEFAULT падал на applyTilesToThis.
         */
        public static TileTextureMeta createDefault() {
            return new TileTextureMeta(Optional.empty(), Optional.empty(), new HashSet<>(), new HashSet<>(), new HashSet<>(),
                    new HashSet<>(), new HashSet<>(), new HashSet<>(), new HashSet<>());
        }

        private List<Set<ExtraCodecs.TagOrElementLocation>> references() {
            return List.of(tilesTo, tilesToHorizontal, tilesToVertical, tilesToThis, tilesToThisHorizontal, tilesToThisVertical);
        }

        void warnMissing(ResourceLocation thisId, Set<ResourceLocation> ids) {
            for (var refs : references()) {
                for (var ref : refs) {
                    if (!ref.tag() && !ids.contains(ref.id())) {
                        AntiqueAtlasReborn.LOGGER.warn("Tile texture {} references texture {}, which is missing", thisId, ref.id());
                    }
                }
            }
        }

        void inheritFromAncestor(TileTextureMeta other) {
            if (other.borderType.isPresent()) borderType = other.borderType;
            tags.addAll(other.tags);
            tilesTo.addAll(other.tilesTo);
            tilesToHorizontal.addAll(other.tilesToHorizontal);
            tilesToVertical.addAll(other.tilesToVertical);
            tilesToThis.addAll(other.tilesToThis);
            tilesToThisHorizontal.addAll(other.tilesToThisHorizontal);
            tilesToThisVertical.addAll(other.tilesToThisVertical);
        }

        void substituteTags(ResourceLocation thisId, Map<ResourceLocation, Set<ResourceLocation>> textureTags, boolean log) {
            for (var refs : references()) {
                var tagRefs = new HashSet<ExtraCodecs.TagOrElementLocation>();
                for (var ref : refs) {
                    if (ref.tag()) tagRefs.add(ref);
                }
                if (tagRefs.isEmpty()) continue;
                refs.removeAll(tagRefs);
                for (var tagRef : tagRefs) {
                    var ids = textureTags.getOrDefault(tagRef.id(), Set.of());
                    if (ids.isEmpty() && log) AntiqueAtlasReborn.LOGGER.warn("Tile texture {} references tag {}, which is empty", thisId, tagRef.id());
                    for (var id : ids) refs.add(new ExtraCodecs.TagOrElementLocation(id, false));
                }
            }
        }

        void applyTilesToThis(ResourceLocation thisId, Map<ResourceLocation, TileTextureMeta> map, boolean log) {
            applyTilesToThis(thisId, tilesToThis, map, log, m -> m.tilesTo);
            applyTilesToThis(thisId, tilesToThisHorizontal, map, log, m -> m.tilesToHorizontal);
            applyTilesToThis(thisId, tilesToThisVertical, map, log, m -> m.tilesToVertical);
        }

        private static void applyTilesToThis(ResourceLocation thisId, Set<ExtraCodecs.TagOrElementLocation> refs, Map<ResourceLocation, TileTextureMeta> map,
                                             boolean log, Function<TileTextureMeta, Set<ExtraCodecs.TagOrElementLocation>> target) {
            for (var ref : refs) {
                if (ref.tag()) throw new IllegalStateException("tags must be resolved to apply tilesToThis!");
                var other = map.get(ref.id());
                if (other != null) target.apply(other).add(new ExtraCodecs.TagOrElementLocation(thisId, false));
                else if (log) AntiqueAtlasReborn.LOGGER.warn("Tile texture {} references texture {}, which is missing", thisId, ref.id());
            }
        }

        public TileTexture.Builder toBuilder(ResourceLocation thisId) {
            return new TileTexture.Builder(thisId, borderType.orElse(BorderType.OUTER) == BorderType.INNER,
                    ids(tilesTo), ids(tilesToHorizontal), ids(tilesToVertical));
        }

        private static Set<ResourceLocation> ids(Set<ExtraCodecs.TagOrElementLocation> refs) {
            var out = new HashSet<ResourceLocation>(refs.size());
            for (var ref : refs) out.add(ref.id());
            return out;
        }

        public Optional<ResourceLocation> parent() { return parent; }
        public Optional<BorderType> borderType() { return borderType; }
        public Set<ResourceLocation> tags() { return tags; }
        public Set<ExtraCodecs.TagOrElementLocation> tilesTo() { return tilesTo; }
        public Set<ExtraCodecs.TagOrElementLocation> tilesToHorizontal() { return tilesToHorizontal; }
        public Set<ExtraCodecs.TagOrElementLocation> tilesToVertical() { return tilesToVertical; }
        public Set<ExtraCodecs.TagOrElementLocation> tilesToThis() { return tilesToThis; }
        public Set<ExtraCodecs.TagOrElementLocation> tilesToThisHorizontal() { return tilesToThisHorizontal; }
        public Set<ExtraCodecs.TagOrElementLocation> tilesToThisVertical() { return tilesToThisVertical; }

        public enum BorderType {
            OUTER, INNER
        }
    }
}
