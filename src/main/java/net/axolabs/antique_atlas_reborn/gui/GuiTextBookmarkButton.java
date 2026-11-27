package net.axolabs.antique_atlas_reborn.gui;

import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.gui.base.GuiComponentButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Линейка масштаба. Активна (выдвигается и кликается), только когда масштаб не 1:1.
 */
public class GuiTextBookmarkButton extends GuiComponentButton {
    private static final int WIDTH = 24;
    private static final int HEIGHT = 18;

    private final Component title;
    private String label = MapScale.SCALE_1C.getLabel();
    private int textColor = MapScale.SCALE_1C.getColor();
    private boolean active;


    public GuiTextBookmarkButton(Component title) {
        this.title = title;
        setSize(WIDTH, HEIGHT);
    }

    public void setScale(MapScale scale) {
        label = scale.getLabel();
        textColor = scale.getColor();
        active = scale != MapScale.SCALE_1C;
    }

    @Override
    protected void onClick() {
        if (active) super.onClick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var lifted = hovered && active;
        GuiRender.color(1, 1, 1, 1);
        Textures.RULER.draw(graphics, getGuiX(), getGuiY(), 0, lifted ? 0 : HEIGHT, WIDTH, HEIGHT);
        graphics.drawString(font, label, getGuiX() + (lifted ? 5 : 2) + (label.length() < 3 ? 3 : 0),
                getGuiY() + 5, textColor, false);
        if (lifted) drawTooltip(title);
    }
}
