package net.axolabs.antique_atlas_reborn.structure.client;

import net.axolabs.antique_atlas_reborn.client.render.AtlasRenderTypes;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.texture.ATexture;
import net.axolabs.antique_atlas_reborn.util.CodecUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.4 {
/*import net.minecraft.server.packs.metadata.MetadataSectionType;
*///?} else {
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
//?}
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Иконка структуры из textures/atlas/marker/&lt;id&gt;.png. Мипы лежат в той же png правее основной картинки,
 * каждый вдвое меньше предыдущего; уровень выбирается по числу чанков в тайле.
 */
public record StructureMarkerTexture(ResourceLocation texture, int width, int height, int mipLevels,
                                     int offsetX, int offsetY, int nearClip, int farClip) {
    private static final String PATH_PREFIX = "textures/atlas/marker/";
    private static final int DEFAULT_SIZE = 32;


    public static @Nullable StructureMarkerTexture load(ResourceManager manager, ResourceLocation id) {
        var texture = id.withPath(p -> PATH_PREFIX + p + ".png");
        var resource = manager.getResource(texture);
        if (resource.isEmpty()) return null;

        var meta = Meta.DEFAULT;
        try {
            meta = resource.get().metadata().getSection(Meta.METADATA).orElse(Meta.DEFAULT);
        } catch (Exception e) {
            AntiqueAtlasReborn.LOGGER.error("Не удалось прочитать метаданные метки {}", texture, e);
        }

        int width = meta.textureWidth.orElse(DEFAULT_SIZE);
        int height = meta.textureHeight.orElse(DEFAULT_SIZE);
        return new StructureMarkerTexture(texture, width, height,
                meta.mipLevels.orElse(0),
                meta.offsetX.orElse(-width / 2),
                meta.offsetY.orElse(-height / 2),
                meta.nearClip.orElse(1),
                meta.farClip.orElse(Integer.MAX_VALUE));
    }

    public boolean isVisible(int tileChunks) {
        return tileChunks >= nearClip && tileChunks <= farClip;
    }

    public boolean isHovered(int dx, int dy, int tileChunks) {
        int mip = mipLevel(tileChunks);
        int x = offsetX >> mip, y = offsetY >> mip;
        return dx >= x && dy >= y && dx < x + (width >> mip) && dy < y + (height >> mip);
    }

    public void draw(GuiGraphics graphics, int x, int y, int tileChunks) {
        int mip = mipLevel(tileChunks);
        int w = width >> mip, h = height >> mip;
        GuiRender.blit(graphics, texture, x + (offsetX >> mip), y + (offsetY >> mip), w, h, u(mip), 0, w, h, fullWidth(), height);
    }

    /** Мини-карта в руке: без мипов, размер умножается на scale. */
    public void drawWithLight(QuadBuffers buffer, PoseStack pose, int x, int y, float scale, int light) {
        float x0 = x + offsetX * scale, y0 = y + offsetY * scale;
        ATexture.quad(buffer.getBuffer(AtlasRenderTypes.text(texture)), pose.last(), x0, y0, x0 + width * scale, y0 + height * scale,
                0, 0, width / (float) fullWidth(), 1, ATexture.WHITE, light);
    }

    /**
     * HUD-миникарта: мип выбирается как в атласе плюс mipBias (иконка мельче),
     * если мипов не хватает — оставшееся уменьшение делается масштабом.
     */
    public void drawWithLight(QuadBuffers buffer, PoseStack.Pose pose, float x, float y, int tileChunks, int mipBias,
                              float iconScale, int light, int argb) {
        int wanted = Math.max(0, Mth.ceillog2(Math.max(1, tileChunks)) + mipBias);
        int mip = Math.min(wanted, mipLevels);
        float scale = iconScale / (1 << (wanted - mip));
        float w = width >> mip, h = height >> mip;
        float x0 = x + (offsetX >> mip) * scale, y0 = y + (offsetY >> mip) * scale;
        float full = fullWidth(), u0 = u(mip) / full;
        ATexture.quad(buffer.getBuffer(AtlasRenderTypes.text(texture)), pose, x0, y0, x0 + w * scale, y0 + h * scale,
                u0, 0, u0 + w / full, h / (float) height, argb, light);
    }

    /** Половина размера иконки на HUD-миникарте — для отсечения по рамке. */
    public float hudHalfSize(int tileChunks, int mipBias, float iconScale) {
        int wanted = Math.max(0, Mth.ceillog2(Math.max(1, tileChunks)) + mipBias);
        return Math.max(width, height) / 2f / (1 << wanted) * iconScale;
    }

    private int mipLevel(int tileChunks) {
        return Mth.clamp(Mth.ceillog2(tileChunks), 0, mipLevels);
    }

    private int fullWidth() {
        int full = width;
        for (int i = 1; i <= mipLevels; i++) full += width >> i;
        return full;
    }

    private int u(int mip) {
        int u = 0;
        for (int i = 0; i < mip; i++) u += width >> i;
        return u;
    }

    private record Meta(Optional<Integer> textureWidth, Optional<Integer> textureHeight, Optional<Integer> mipLevels,
                        Optional<Integer> offsetX, Optional<Integer> offsetY, Optional<Integer> nearClip, Optional<Integer> farClip) {
        static final Meta DEFAULT = new Meta(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

        static final Codec<Meta> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf("textureWidth").forGetter(Meta::textureWidth),
                Codec.INT.optionalFieldOf("textureHeight").forGetter(Meta::textureHeight),
                Codec.INT.optionalFieldOf("mipLevels").forGetter(Meta::mipLevels),
                Codec.INT.optionalFieldOf("offsetX").forGetter(Meta::offsetX),
                Codec.INT.optionalFieldOf("offsetY").forGetter(Meta::offsetY),
                Codec.INT.optionalFieldOf("nearClip").forGetter(Meta::nearClip),
                Codec.INT.optionalFieldOf("farClip").forGetter(Meta::farClip)
        ).apply(instance, Meta::new));

        //? if >=1.21.4 {
        /*static final MetadataSectionType<Meta> METADATA = CodecUtil.metadataSection(CODEC, AntiqueAtlasReborn.prefix("marker"));
        *///?} else {
        static final MetadataSectionSerializer<Meta> METADATA = CodecUtil.metadataSection(CODEC, AntiqueAtlasReborn.prefix("marker"));
        //?}
    }
}
