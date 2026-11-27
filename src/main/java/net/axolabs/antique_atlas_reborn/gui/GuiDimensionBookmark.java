package net.axolabs.antique_atlas_reborn.gui;

import it.unimi.dsi.fastutil.HashCommon;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.client.texture.Texture;
import net.axolabs.antique_atlas_reborn.data.scanning.TileDetectorTwilight;
import net.axolabs.antique_atlas_reborn.gui.base.GuiToggleButton;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Закладка измерения снизу книги.
 */
public class GuiDimensionBookmark extends GuiToggleButton {
    public static final int WIDTH = 18;
    public static final int HEIGHT = 24;
    private static final int ICON_SIZE = 16;
    /** Светлый силуэт: для измерений без своей иконки тонируется светлым оттенком цвета закладки. */
    private static final ITexture UNKNOWN_ICON = new Texture(AntiqueAtlasReborn.prefix("textures/gui/icons/unknown_dimension.png"), ICON_SIZE, ICON_SIZE);
    private static final float UNKNOWN_SATURATION = 0.55f;
    private static final float UNKNOWN_VALUE = 0.8f;
    /** Насколько иконка-силуэт светлее закладки (доля белого). */
    private static final float ICON_LIGHTEN = 0.6f;

    private static final Map<ResourceKey<Level>, Style> STYLES = Map.of(
            Level.OVERWORLD, new Style("flat_world_preset.minecraft.overworld", 0x5E7C16),
            Level.NETHER, new Style("advancements.nether.root.title", 0xB02E26),
            Level.END, new Style("advancements.end.root.title", 0xFED83D),
            TileDetectorTwilight.DIMENSION, new Style("gui.antique_atlas_reborn.dimension.twilightforest.twilight_forest", 0x4E6E68)
    );

    private final ResourceKey<Level> dimension;
    private final ITexture icon;
    private final Component title;
    private final float red;
    private final float green;
    private final float blue;
    /** null — своя иконка измерения, рисуется без тонировки. */
    private final float @Nullable [] iconTint;


    public GuiDimensionBookmark(ResourceKey<Level> dimension) {
        this.dimension = dimension;
        var ownIcon = iconFor(dimension.location());
        this.icon = ownIcon != null ? ownIcon : UNKNOWN_ICON;

        var style = STYLES.get(dimension);
        var color = style != null ? style.color() : hashColor(dimension.location());
        this.title = style != null ? Component.translatable(style.nameKey()) : Component.literal(prettyName(dimension.location()));
        this.red = ColorUtil.red(color) / 255f;
        this.green = ColorUtil.green(color) / 255f;
        this.blue = ColorUtil.blue(color) / 255f;
        this.iconTint = ownIcon != null ? null : new float[]{
                Mth.lerp(ICON_LIGHTEN, red, 1), Mth.lerp(ICON_LIGHTEN, green, 1), Mth.lerp(ICON_LIGHTEN, blue, 1)};
        setSize(WIDTH, HEIGHT);
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    public Component getTitle() {
        return title;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var extended = hovered || isSelected();
        GuiRender.color(red, green, blue, 1);
        Textures.BOOKMARKS_BOTTOM.draw(graphics, getGuiX(), getGuiY(), extended ? 0 : WIDTH, 0, WIDTH, HEIGHT);
        if (iconTint != null) GuiRender.color(iconTint[0], iconTint[1], iconTint[2], 1);
        else GuiRender.color(1, 1, 1, 1);
        icon.draw(graphics, getGuiX() + 1, getGuiY() + (extended ? 3 : 2), ICON_SIZE, ICON_SIZE);
        GuiRender.color(1, 1, 1, 1);
        if (hovered) drawTooltip(title);
    }

    private static @Nullable ITexture iconFor(ResourceLocation dimensionId) {
        var id = dimensionId.withPath("textures/atlas/dimension/" + dimensionId.getPath() + ".png");
        if (Minecraft.getInstance().getResourceManager().getResource(id).isEmpty()) return null;
        return new Texture(id, ICON_SIZE, ICON_SIZE);
    }

    /** Случайный, но постоянный для id измерения цвет закладки. */
    private static int hashColor(ResourceLocation dimensionId) {
        int hash = HashCommon.mix(dimensionId.toString().hashCode());
        float hue = (hash & 0xFFFF) / 65536f;
        float value = UNKNOWN_VALUE - ((hash >>> 16) & 3) * 0.08f;
        return Mth.hsvToRgb(hue, UNKNOWN_SATURATION, value);
    }

    private static String prettyName(ResourceLocation id) {
        var words = id.getPath().split("[/_-]");
        var builder = new StringBuilder();
        for (var word : words) {
            if (word.isEmpty()) continue;
            if (!builder.isEmpty()) builder.append(' ');
            builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return builder.toString();
    }

    private record Style(String nameKey, int color) {
    }
}
