package net.axolabs.antique_atlas_reborn.gui;

import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Иконка, которая рисуется вместо курсора. pointX/pointY — «острие» на текстуре.
 */
public record GuiCursor(ITexture texture, int width, int height, int pointX, int pointY) {

    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        texture.draw(graphics, mouseX - pointX, mouseY - pointY, width, height);
    }
}
