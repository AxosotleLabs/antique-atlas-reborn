package net.axolabs.antique_atlas_reborn.texture;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.render.AtlasRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Set;

public final class TileTexture {
    private static final String PATH_PREFIX = "textures/atlas/tile/";
    private static final String PATH_SUFFIX = ".png";

    /** Отладка тайлов: неизвестные биомы рисуются яркой тестовой текстурой вместо пергамента с вопросами. */
    public static final boolean DEBUG_TILES = false;

    public static final TileTexture DEFAULT = empty(AntiqueAtlasReborn.prefix(DEBUG_TILES ? "test" : "missing"), false);

    private final ResourceLocation id;
    private final boolean innerBorder;
    private final Set<TileTexture> tilesTo;
    private final Set<TileTexture> tilesToHorizontal;
    private final Set<TileTexture> tilesToVertical;

    private RenderType renderType;


    public TileTexture(ResourceLocation id, boolean innerBorder, Set<TileTexture> tilesTo,
                       Set<TileTexture> tilesToHorizontal, Set<TileTexture> tilesToVertical) {
        this.id = id;
        this.innerBorder = innerBorder;
        this.tilesTo = tilesTo;
        this.tilesToHorizontal = tilesToHorizontal;
        this.tilesToVertical = tilesToVertical;
    }

    public static TileTexture empty(ResourceLocation id, boolean innerBorder) {
        return new TileTexture(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), PATH_PREFIX + id.getPath() + PATH_SUFFIX),
                innerBorder, new ReferenceOpenHashSet<>(), new ReferenceOpenHashSet<>(), new ReferenceOpenHashSet<>());
    }

    /**
     * Путь к png текстуры.
     */
    public ResourceLocation id() {
        return id;
    }

    public String displayId() {
        var path = id.getPath();
        var trimmed = path.substring(PATH_PREFIX.length(), path.length() - PATH_SUFFIX.length());
        return id.getNamespace().equals(AntiqueAtlasReborn.MODID) ? trimmed : id.getNamespace() + ":" + trimmed;
    }

    public RenderType renderType() {
        if (renderType == null) renderType = AtlasRenderTypes.text(id);
        return renderType;
    }


    public boolean tiles(TileTexture other) {
        return this == other || (innerBorder ^ (tilesTo.contains(other) || tilesToHorizontal.contains(other) || tilesToVertical.contains(other)));
    }

    public boolean tilesHorizontally(TileTexture other) {
        return this == other || (innerBorder ^ (tilesTo.contains(other) || tilesToHorizontal.contains(other)));
    }

    public boolean tilesVertically(TileTexture other) {
        return this == other || (innerBorder ^ (tilesTo.contains(other) || tilesToVertical.contains(other)));
    }

    public record Builder(ResourceLocation id, boolean innerBorder, Set<ResourceLocation> tilesTo,
                          Set<ResourceLocation> tilesToHorizontal, Set<ResourceLocation> tilesToVertical) {

        public TileTexture build(Map<ResourceLocation, TileTexture> emptyTextures) {
            var texture = emptyTextures.get(id);
            resolve(tilesTo, texture.tilesTo, emptyTextures);
            resolve(tilesToHorizontal, texture.tilesToHorizontal, emptyTextures);
            resolve(tilesToVertical, texture.tilesToVertical, emptyTextures);
            return texture;
        }

        private static void resolve(Set<ResourceLocation> ids, Set<TileTexture> out, Map<ResourceLocation, TileTexture> textures) {
            for (var id : ids) {
                var texture = textures.get(id);
                if (texture != null) out.add(texture);
            }
        }
    }
}
