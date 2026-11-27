package net.axolabs.antique_atlas_reborn.gui;

import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.gui.base.GuiToggleButton;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Малая закладка слоя пещер — вплотную справа от закладки своего измерения.
 */
public class GuiCaveBookmark extends GuiToggleButton {
    public static final int WIDTH = 12;
    public static final int HEIGHT = 16;
    private static final int ICON_SIZE = 10;
    /** Тёмно-каменный серо-синий. */
    private static final int COLOR = 0x5C6878;

    private final ResourceKey<Level> layer;
    private final Component title;


    public GuiCaveBookmark(ResourceKey<Level> dimension, Component dimensionTitle) {
        this.layer = CaveLayers.of(dimension);
        this.title = Component.translatable("gui.antique_atlas_reborn.caves.tooltip", dimensionTitle);
        setSize(WIDTH, HEIGHT);
    }

    public ResourceKey<Level> getLayer() {
        return layer;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var extended = hovered || isSelected();
        GuiRender.color(ColorUtil.red(COLOR) / 255f, ColorUtil.green(COLOR) / 255f,
                ColorUtil.blue(COLOR) / 255f, 1);
        Textures.BOOKMARKS_BOTTOM_SMALL.draw(graphics, getGuiX(), getGuiY(), extended ? 0 : WIDTH, 0, WIDTH, HEIGHT);
        GuiRender.color(1, 1, 1, 1);
        Textures.ICON_CAVES.draw(graphics, getGuiX() + 1, getGuiY() + (extended ? 3 : 2), ICON_SIZE, ICON_SIZE);
        if (hovered) drawTooltip(title);
    }
}
