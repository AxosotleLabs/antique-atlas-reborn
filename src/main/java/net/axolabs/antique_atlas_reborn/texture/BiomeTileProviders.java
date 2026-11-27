package net.axolabs.antique_atlas_reborn.texture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.util.ConventionalTags;
import net.axolabs.antique_atlas_reborn.util.IdUtil;
import net.axolabs.antique_atlas_reborn.util.JsonReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class BiomeTileProviders extends JsonReloadListener {
    private static final BiomeTileProviders INSTANCE = new BiomeTileProviders();
    private static final String FEATURE_PREFIX = "feature/";

    private final Map<ResourceLocation, TerrainTileProvider> tileProviders = new HashMap<>();
    private final Map<ResourceLocation, ResourceLocation> biomeFallbacks = new HashMap<>();
    // rawId (с суффиксом высоты) → варианты текстур; сбрасывается при любой перезагрузке
    private final Object2ObjectOpenHashMap<ResourceLocation, TileTexture[]> resolved = new Object2ObjectOpenHashMap<>();
    private boolean hasFallbacks = false;


    private BiomeTileProviders() {
        super("atlas/biome");
    }

    public static BiomeTileProviders getInstance() {
        return INSTANCE;
    }

    /**
     * Текстура тайла для рендера. null для пустой местности — такая клетка не рисуется.
     */
    public @Nullable TileTexture getTextureFor(@Nullable ResourceLocation rawId, int chunkX, int chunkZ) {
        if (rawId == null) return null;
        var variants = resolved.get(rawId);
        if (variants == null) {
            variants = resolve(rawId);
            resolved.put(rawId, variants);
        }
        return TerrainTileProvider.pick(variants, chunkX, chunkZ);
    }

    public @Nullable TileTexture getTextureFor(@Nullable ResourceLocation rawId, ChunkPos pos) {
        return getTextureFor(rawId, pos.x, pos.z);
    }

    public TerrainTileProvider getTileProvider(ResourceLocation providerId) {
        var provider = tileProviders.get(providerId);
        if (provider != null) return provider;
        var fallback = biomeFallbacks.get(providerId);
        if (fallback == null) return TerrainTileProvider.DEFAULT;
        return tileProviders.getOrDefault(fallback, TerrainTileProvider.DEFAULT);
    }

    public void invalidateCache() {
        resolved.clear();
    }

    public boolean hasFallbacks() {
        return hasFallbacks;
    }

    public void clearFallbacks() {
        hasFallbacks = false;
        biomeFallbacks.clear();
        resolved.clear();
    }

    public void registerFallbacks(Registry<Biome> biomes) {
        biomeFallbacks.clear();
        var log = TileTextures.isLoggingEnabled();
        for (var holder : biomes.holders().toList()) {
            var biomeId = holder.key().location();
            if (tileProviders.containsKey(biomeId)) continue;

            var fallback = getFallbackBiome(holder);
            if (fallback != null && tileProviders.containsKey(fallback)) {
                biomeFallbacks.put(biomeId, fallback);
            } else if (log) {
                if (fallback != null) AntiqueAtlasReborn.LOGGER.warn("Fallback biome for {} is {}, which has no tile provider", biomeId, fallback);
                else AntiqueAtlasReborn.LOGGER.warn("No fallback found for {}: biome is not in any vanilla or conventional tag", biomeId);
            }
        }
        hasFallbacks = true;
        resolved.clear();
    }

    /**
     * Пересчитать фоллбеки по реестру биомов текущего мира (если он загружен).
     */
    public void refreshFallbacks() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            clearFallbacks();
            return;
        }
        registerFallbacks(level.registryAccess().registryOrThrow(Registries.BIOME));
    }

    private TileTexture[] resolve(ResourceLocation rawId) {
        var aliases = BiomeCompatAliases.getInstance();
        var path = rawId.getPath();
        if (path.startsWith(FEATURE_PREFIX)) {
            var mapped = aliases.remap(rawId);
            return getTileProvider(mapped != null ? mapped : rawId).getTextures(null);
        }

        // биомы вида soul_sand_valley: без этого "_valley" отрезался бы как суффикс высоты
        var whole = aliases.remap(rawId);
        if (whole == null) whole = rawId;
        if (tileProviders.containsKey(whole)) return tileProviders.get(whole).getTextures(null);

        TileElevation elevation = null;
        var baseId = rawId;
        for (var lvl : TileElevation.VALUES) {
            if (!path.endsWith(lvl.getSuffix())) continue;
            baseId = ResourceLocation.fromNamespaceAndPath(rawId.getNamespace(), path.substring(0, path.length() - lvl.getSuffix().length()));
            elevation = lvl;
            break;
        }

        var mapped = aliases.remap(baseId);
        if (mapped != null) baseId = mapped;
        return getTileProvider(baseId).getTextures(elevation);
    }

    private static @Nullable ResourceLocation getFallbackBiome(Holder<Biome> biome) {
        if (biome.is(ConventionalTags.Biomes.IS_VOID)) return Biomes.THE_VOID.location();
        if (biome.is(BiomeTags.IS_END)) {
            return biome.is(ConventionalTags.Biomes.IS_LUSH) ? Biomes.END_HIGHLANDS.location() : Biomes.END_BARRENS.location();
        }
        if (biome.is(ConventionalTags.Biomes.IS_NETHER_FOREST)) return Biomes.WARPED_FOREST.location();
        if (biome.is(BiomeTags.IS_NETHER)) return Biomes.SOUL_SAND_VALLEY.location();
        if (biome.is(ConventionalTags.Biomes.IS_SWAMP)) return Biomes.SWAMP.location();
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
            return biome.is(ConventionalTags.Biomes.IS_COLD) ? Biomes.FROZEN_RIVER.location() : Biomes.RIVER.location();
        }
        if (biome.is(ConventionalTags.Biomes.IS_BEACH)) return Biomes.BEACH.location();
        if (biome.is(BiomeTags.IS_JUNGLE)) return Biomes.JUNGLE.location();
        if (biome.is(ConventionalTags.Biomes.IS_FLORAL)) return Biomes.FLOWER_FOREST.location();
        if (biome.is(BiomeTags.IS_SAVANNA)) return Biomes.SAVANNA.location();
        if (biome.is(BiomeTags.IS_BADLANDS)) return Biomes.BADLANDS.location();
        if (biome.is(ConventionalTags.Biomes.IS_CONIFEROUS_TREE) || biome.is(BiomeTags.IS_TAIGA)) {
            return biome.is(ConventionalTags.Biomes.IS_SNOWY) || biome.is(ConventionalTags.Biomes.IS_COLD) ? Biomes.SNOWY_TAIGA.location() : Biomes.TAIGA.location();
        }
        if (biome.is(ConventionalTags.Biomes.IS_BIRCH_FOREST)) return Biomes.BIRCH_FOREST.location();
        if (biome.is(BiomeTags.IS_FOREST)) return Biomes.FOREST.location();
        if (biome.is(ConventionalTags.Biomes.IS_PLAINS) || biome.is(ConventionalTags.Biomes.IS_SNOWY)) {
            return biome.is(ConventionalTags.Biomes.IS_COLD) || biome.is(ConventionalTags.Biomes.IS_SNOWY) ? Biomes.SNOWY_PLAINS.location() : Biomes.PLAINS.location();
        }
        if (biome.is(ConventionalTags.Biomes.IS_DESERT) || biome.is(ConventionalTags.Biomes.IS_SANDY) || biome.is(ConventionalTags.Biomes.IS_DEAD) || biome.is(ConventionalTags.Biomes.IS_WASTELAND)) {
            return Biomes.DESERT.location();
        }
        if (biome.is(ConventionalTags.Biomes.IS_COLD)) return Biomes.FROZEN_OCEAN.location();
        if (biome.is(ConventionalTags.Biomes.IS_PLATEAU)) return Biomes.MEADOW.location();
        if (biome.is(ConventionalTags.Biomes.IS_WINDSWEPT)) return Biomes.WINDSWEPT_HILLS.location();
        if (biome.is(ConventionalTags.Biomes.IS_MOUNTAIN_PEAK)) return Biomes.JAGGED_PEAKS.location();
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(ConventionalTags.Biomes.IS_MOUNTAIN_SLOPE)) return Biomes.STONY_PEAKS.location();
        if (biome.is(ConventionalTags.Biomes.IS_MUSHROOM)) return Biomes.MUSHROOM_FIELDS.location();
        if (biome.is(BiomeTags.IS_HILL)) return Biomes.WINDSWEPT_GRAVELLY_HILLS.location();
        if (biome.is(ConventionalTags.Biomes.IS_UNDERGROUND) || biome.is(ConventionalTags.Biomes.IS_CAVE)) return Biomes.DRIPSTONE_CAVES.location();
        if (biome.is(ConventionalTags.Biomes.IS_SPOOKY)) return Biomes.DARK_FOREST.location();
        if (biome.is(ConventionalTags.Biomes.IS_MAGICAL)) return Biomes.MUSHROOM_FIELDS.location();
        if (biome.is(ConventionalTags.Biomes.IS_DENSE_VEGETATION)) return Biomes.FOREST.location();
        if (biome.is(ConventionalTags.Biomes.IS_SPARSE_VEGETATION)) return Biomes.PLAINS.location();
        if (biome.is(ConventionalTags.Biomes.IS_HOT)) return Biomes.DESERT.location();
        if (biome.is(ConventionalTags.Biomes.IS_DRY)) return Biomes.BADLANDS.location();
        if (biome.is(ConventionalTags.Biomes.IS_WET)) return Biomes.SWAMP.location();
        return null;
    }

    private static TileTexture getTexture(Map<ResourceLocation, TileTexture> textures, String id) {
        var texture = textures.get(IdUtil.parse(id));
        if (texture == null) throw new IllegalStateException("texture %s is not present!".formatted(id));
        return texture;
    }

    public static @Nullable List<TileTexture> resolveTextureJson(Map<ResourceLocation, TileTexture> textures, JsonElement json) {
        if (json instanceof JsonPrimitive primitive && primitive.isString()) {
            return List.of(getTexture(textures, primitive.getAsString()));
        }
        if (json instanceof JsonArray array) {
            var list = new ArrayList<TileTexture>(array.size());
            for (var element : array) list.add(getTexture(textures, element.getAsString()));
            return list;
        }
        if (json instanceof JsonObject object && isWeighted(object)) {
            // {"id": вес} — вес = число повторов в списке вариантов
            var list = new ArrayList<TileTexture>();
            for (var entry : object.entrySet()) {
                var texture = getTexture(textures, entry.getKey());
                for (int i = entry.getValue().getAsInt(); i > 0; i--) list.add(texture);
            }
            return list;
        }
        return null;
    }

    private static boolean isWeighted(JsonObject object) {
        for (var entry : object.entrySet()) {
            if (!(entry.getValue() instanceof JsonPrimitive p) || !p.isNumber()) return false;
        }
        return true;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        var log = TileTextures.isLoggingEnabled();

        tileProviders.clear();
        resolved.clear();

        var textures = TileTextures.getInstance().getTextures();
        var unusedTextures = new HashSet<TileTexture>();
        for (var texture : textures.values()) {
            if (texture.displayId().startsWith("biome")) unusedTextures.add(texture);
        }
        var providerParents = new HashMap<ResourceLocation, ResourceLocation>();

        for (var fileEntry : prepared.entrySet()) {
            var fileId = fileEntry.getKey();
            if (fileId.getPath().startsWith("compat/")) continue;
            try {
                var fileJson = fileEntry.getValue().getAsJsonObject();
                if (fileJson.has("parent")) {
                    providerParents.put(fileId, IdUtil.parse(fileJson.getAsJsonPrimitive("parent").getAsString()));
                    continue;
                }
                var textureJson = fileJson.get("textures");
                var defaultTextures = resolveTextureJson(textures, textureJson);
                if (defaultTextures != null) {
                    defaultTextures.forEach(unusedTextures::remove);
                    tileProviders.put(fileId, new TerrainTileProvider(fileId, defaultTextures));
                    continue;
                }
                tileProviders.put(fileId, new TerrainTileProvider(fileId, parseElevations(textures, textureJson.getAsJsonObject(), unusedTextures)));
            } catch (Exception e) {
                AntiqueAtlasReborn.LOGGER.error("Error reading biome tile provider {}", fileId, e);
            }
        }

        resolveParents(providerParents);

        if (log) {
            for (var texture : unusedTextures) {
                if (texture.displayId().startsWith("test") || texture.displayId().startsWith("missing") || texture.displayId().startsWith("base")) continue;
                AntiqueAtlasReborn.LOGGER.warn("Tile texture {} isn't referenced by any biome tile provider", texture.displayId());
            }
        }

        refreshFallbacks();
    }

    private static Map<TileElevation, List<TileTexture>> parseElevations(Map<ResourceLocation, TileTexture> textures, JsonObject json,
                                                                        HashSet<TileTexture> unusedTextures) {
        var result = new EnumMap<TileElevation, List<TileTexture>>(TileElevation.class);
        var skipped = EnumSet.noneOf(TileElevation.class);
        List<TileTexture> last = null;
        // пропущенные уровни берут текстуры следующего заданного, хвост — последнего
        for (var elevation : TileElevation.VALUES) {
            if (!json.has(elevation.getName())) {
                skipped.add(elevation);
                continue;
            }
            last = resolveTextureJson(textures, json.get(elevation.getName()));
            if (last == null) throw new IllegalStateException("Malformed object %s in textures object!".formatted(elevation.getName()));
            last.forEach(unusedTextures::remove);
            result.put(elevation, last);
            for (var s : skipped) result.put(s, last);
            skipped.clear();
        }
        if (last == null) throw new IllegalStateException("No elevation keys were found in the textures object!");
        for (var s : skipped) result.put(s, last);
        return result;
    }

    private void resolveParents(Map<ResourceLocation, ResourceLocation> parents) {
        // цепочки parent → parent разрешаем, пока есть прогресс
        var pending = new HashMap<>(parents);
        var progress = true;
        while (!pending.isEmpty() && progress) {
            progress = false;
            var it = pending.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                var parent = tileProviders.get(entry.getValue());
                if (parent == null) continue;
                tileProviders.put(entry.getKey(), parent);
                it.remove();
                progress = true;
            }
        }
        pending.forEach((id, parentId) -> AntiqueAtlasReborn.LOGGER.error("Error reading biome tile provider {}: parent {} doesn't exist", id, parentId));
    }
}
