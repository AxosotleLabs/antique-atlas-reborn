package net.axolabs.antique_atlas_reborn.client.render;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

//? if >=1.21.11 {
/*import net.minecraft.client.renderer.rendertype.RenderTypes;
*///?}

/**
 * RenderType'ы плоских текстур атласа (тайлы, метки, бумага): RenderType.text — без освещения и с прозрачностью.
 * Помнит текстуру каждого типа: на 1.21.6+ GUI рисуется не через RenderType, и {@link GuiBuffer} берёт текстуру отсюда.
 */
public final class AtlasRenderTypes {
    private static final Map<RenderType, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();


    private AtlasRenderTypes() {
    }

    public static RenderType text(ResourceLocation texture) {
        //? if >=1.21.11 {
        /*var type = RenderTypes.text(texture);
        *///?} else {
        var type = RenderType.text(texture);
        //?}
        TEXTURES.putIfAbsent(type, texture);
        return type;
    }

    public static @Nullable ResourceLocation textureOf(RenderType type) {
        return TEXTURES.get(type);
    }
}
