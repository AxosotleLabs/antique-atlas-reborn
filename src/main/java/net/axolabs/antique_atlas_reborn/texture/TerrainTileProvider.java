package net.axolabs.antique_atlas_reborn.texture;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.util.MathUtil;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public final class TerrainTileProvider {
    public static final TerrainTileProvider DEFAULT = new TerrainTileProvider(AntiqueAtlasReborn.prefix("missing"), List.of(TileTexture.DEFAULT));

    private final ResourceLocation id;
    // [elevation.ordinal()][variation]
    private final TileTexture[][] textures = new TileTexture[TileElevation.VALUES.length][];


    public TerrainTileProvider(ResourceLocation id, List<TileTexture> textures) {
        this.id = id;
        if (textures.isEmpty()) throw new IllegalArgumentException("No textures in " + id);
        var array = textures.toArray(TileTexture[]::new);
        for (var elevation : TileElevation.VALUES) this.textures[elevation.ordinal()] = array;
    }

    public TerrainTileProvider(ResourceLocation id, Map<TileElevation, List<TileTexture>> textures) {
        this.id = id;
        for (var elevation : TileElevation.VALUES) {
            var list = textures.get(elevation);
            if (list == null || list.isEmpty()) throw new IllegalArgumentException("No textures for elevation " + elevation + " in " + id);
            this.textures[elevation.ordinal()] = list.toArray(TileTexture[]::new);
        }
    }

    public ResourceLocation id() {
        return id;
    }

    public TileTexture[] getTextures(@Nullable TileElevation elevation) {
        return textures[(elevation == null ? TileElevation.VALLEY : elevation).ordinal()];
    }

    public TileTexture getTexture(int chunkX, int chunkZ, @Nullable TileElevation elevation) {
        return pick(getTextures(elevation), chunkX, chunkZ);
    }

    public static TileTexture pick(TileTexture[] variants, int chunkX, int chunkZ) {
        if (variants.length == 1) return variants[0];
        var variation = (int) (MathUtil.hashCode(chunkX, chunkZ, chunkX * chunkZ) & 0x7FFFFFFF);
        return variants[variation % variants.length];
    }
}
