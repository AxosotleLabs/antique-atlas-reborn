package net.axolabs.antique_atlas_reborn.gui;

import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.gui.base.GuiToggleButton;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

/**
 * Закладка справа от книги. Выбранная закладка остаётся «выдвинутой».
 */
public class GuiBookmarkButton extends GuiToggleButton {
    private static final int WIDTH = 21;
    private static final int HEIGHT = 18;

    private final float red;
    private final float green;
    private final float blue;
    private ITexture iconTexture;
    private Component title;


    public GuiBookmarkButton(ITexture iconTexture, Component title, DyeColor color) {
        var rgb = ColorUtil.dye(color);
        this.red = ColorUtil.red(rgb) / 255f;
        this.green = ColorUtil.green(rgb) / 255f;
        this.blue = ColorUtil.blue(rgb) / 255f;
        this.iconTexture = iconTexture;
        this.title = title;
        setSize(WIDTH, HEIGHT);
    }

    public void setIconTexture(ITexture iconTexture) {
        this.iconTexture = iconTexture;
    }

    public void setTitle(Component title) {
        this.title = title;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var lifted = hovered || isSelected();
        GuiRender.color(red, green, blue, 1);
        Textures.BOOKMARKS.draw(graphics, getGuiX(), getGuiY(), 0, lifted ? 0 : HEIGHT, WIDTH, HEIGHT);
        GuiRender.color(1, 1, 1, 1);
        iconTexture.draw(graphics, getGuiX() + (lifted ? 3 : 2), getGuiY() + 1);
        if (hovered) drawTooltip(title);
    }
}
