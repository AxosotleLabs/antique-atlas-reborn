package net.axolabs.antique_atlas_reborn.marker;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.client.MarkerRenderInfo;
import net.axolabs.antique_atlas_reborn.marker.client.MarkerTextureLoader;
import net.axolabs.antique_atlas_reborn.register.MarkerRegistries;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class MarkerType {
    /** По ключу реестра, а не числовому id: реестр не синхронизируется, и наборы типов у клиента и сервера могут различаться. Неизвестный тип — RED_X_SMALL. */
    public static final StreamCodec<ByteBuf, MarkerType> STREAM_CODEC = ResourceLocation.STREAM_CODEC.map(MarkerType::byId, MarkerType::getId);

    private static final ResourceLocation MISSING_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "missingno");

    private final ResourceLocation icoAccent;
    private final ResourceLocation[] icons;
    private MarkerTextureLoader.Mips mips;
    private ResourceLocation id;

    private int viewSize = 2;
    private int clipMin = -1000;
    private int clipMax = 1000;

    private boolean alwaysShow = false;
    private boolean isTile = false;
    private boolean isTechnical = false;

    private double centerX = 0.5;
    private double centerY = 0.5;

    private int iconIndex = 0;


    public MarkerType(ResourceLocation icoAccent, ResourceLocation... icons) {
        this.icons = icons;
        this.icoAccent = icoAccent;
    }

    /** Ищет тип по id реестра, для старых сохранений — по пути иконки. */
    public static @Nullable MarkerType find(@Nullable ResourceLocation id) {
        if (id == null) return null;
        var registry = MarkerRegistries.MARKER_REGISTRY;
        //? if >=1.21.2 {
        /*if (registry.containsKey(id)) return registry.getValue(id);
        *///?} else {
        if (registry.containsKey(id)) return registry.get(id);
        //?}
        for (var type : registry) {
            if (type.icons.length > 0 && id.equals(type.icons[0])) return type;
        }
        return null;
    }

    public static MarkerType byId(@Nullable ResourceLocation id) {
        var type = find(id);
        return type != null ? type : MarkerRegistries.RED_X_SMALL.get();
    }

    public ResourceLocation getId() {
        if (id == null) id = MarkerRegistries.MARKER_REGISTRY.getKey(this);
        return id;
    }

    public boolean isTechnical() {
        return isTechnical;
    }

    public boolean shouldHide(boolean isHidingMarkers, int scaleIndex) {
        return scaleIndex < clipMin || scaleIndex > clipMax || (!alwaysShow && isHidingMarkers);
    }

    public boolean shouldHover(double x, double y) {
        if (isTechnical || x > 1 || x < 0 || y > 1 || y < 0) return false;
        if (mips == null || iconIndex < 0 || iconIndex >= mips.pixels().length) return true;
        var pixels = mips.pixels()[iconIndex];
        if (pixels == null) return true;
        return pixels.get((int) (pixels.getWidth() * x), (int) (pixels.getHeight() * y));
    }

    public ResourceLocation getIcon() {
        return icons.length == 0 || iconIndex < 0 ? MISSING_TEXTURE : icons[iconIndex];
    }

    public ITexture getTexture() {
        if (mips == null || icons.length == 0 || iconIndex < 0) return null;
        return mips.textures()[iconIndex];
    }

    public ITexture getTextureAccent() {
        if (mips == null || icons.length == 0 || iconIndex < 0) return null;
        return mips.accents()[iconIndex];
    }

    public void calculateMip(double scale, double mapScale, double screenScale) {
        if (mips == null || icons.length <= 1) return;
        int size = (int) (16 * scale * viewSize);
        if (isTile) size *= mapScale;

        var sizes = mips.sizes();
        int closestValue = Integer.MAX_VALUE;
        int closestIndex = -1;
        for (int i = 0; i < sizes.length; i++) {
            if (sizes[i] < closestValue && sizes[i] >= size) {
                closestValue = sizes[i];
                closestIndex = i;
            }
        }
        if (closestIndex > 0) iconIndex = closestIndex;
    }

    public void resetMip() {
        iconIndex = 0;
    }

    public MarkerRenderInfo getRenderInfo(double scale, double mapScale, int color) {
        int size = (int) (16 * scale * viewSize);
        if (isTile) size *= mapScale;
        return new MarkerRenderInfo(getTexture(), getTextureAccent(), -(int) (size * centerX), -(int) (size * centerY), size, size, color);
    }

    /** Размер иконки как в getRenderInfo, но без аллокации — для HUD-миникарты. */
    public int getRenderSize(double scale, double mapScale) {
        int size = (int) (16 * scale * viewSize);
        if (isTile) size *= mapScale;
        return size;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterY() {
        return centerY;
    }

    public void initMips() {
        mips = MarkerTextureLoader.load(icoAccent, icons);
    }

    public MarkerType setSize(int value) {
        this.viewSize = value;
        return this;
    }

    public MarkerType setIsTile(boolean value) {
        this.isTile = value;
        return this;
    }

    public MarkerType setAlwaysShow(boolean value) {
        this.alwaysShow = value;
        return this;
    }

    public MarkerType setClip(int min, int max) {
        this.clipMin = Math.min(min, max);
        this.clipMax = Math.max(min, max);
        return this;
    }

    public MarkerType setCenter(double x, double y) {
        this.centerX = x;
        this.centerY = y;
        return this;
    }

    public MarkerType setIsTechnical(boolean value) {
        this.isTechnical = value;
        return this;
    }
}
