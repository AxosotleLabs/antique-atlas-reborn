package net.axolabs.antique_atlas_reborn.gui;

import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.gui.base.GuiComponentButton;
import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;

/**
 * Метка в списке слева от книги: закладка цвета метки + иконка с цветным акцентом.
 */
public class GuiMarkerBookmark extends GuiComponentButton {
    private static final int WIDTH = 24;
    private static final int HEIGHT = 18;
    private static final int ICON_SIZE = 24;

    private final Marker marker;
    private final @Nullable ITexture iconTexture;
    private final @Nullable ITexture accentTexture;
    private final float red;
    private final float green;
    private final float blue;
    private final boolean hasLabel;


    public GuiMarkerBookmark(Marker marker) {
        this.marker = marker;
        var type = marker.getMarkerType();
        this.iconTexture = type.getTexture();
        this.accentTexture = type.getTextureAccent();
        var color = marker.getColor();
        this.red = ColorUtil.red(color) / 255f;
        this.green = ColorUtil.green(color) / 255f;
        this.blue = ColorUtil.blue(color) / 255f;
        this.hasLabel = !marker.getLabel().getString().isEmpty();
        setSize(WIDTH, HEIGHT);
    }

    public Marker getMarker() {
        return marker;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        GuiRender.color(red, green, blue, 1);
        Textures.BOOKMARKS_LEFT.draw(graphics, getGuiX(), getGuiY(), 0, hovered ? 0 : HEIGHT, WIDTH, HEIGHT);

        var iconX = getGuiX() + (hovered ? 0 : 1);
        var iconY = getGuiY() - 3;
        GuiRender.color(1, 1, 1, 1);
        if (iconTexture != null) iconTexture.draw(graphics, iconX, iconY, ICON_SIZE, ICON_SIZE);
        if (accentTexture != null) {
            GuiRender.color(red, green, blue, 1);
            accentTexture.draw(graphics, iconX, iconY, ICON_SIZE, ICON_SIZE);
        }
        GuiRender.color(1, 1, 1, 1);

        if (hovered && hasLabel) drawTooltip(marker.getLabel());
    }
}
