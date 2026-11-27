package net.axolabs.antique_atlas_reborn.gui.base;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Дети рисуются и ловят мышь только внутри рамки вьюпорта (размер — {@link #setSize(int, int)}).
 */
public class GuiViewport extends GuiComponent {
    private final GuiComponent content = new GuiComponent();


    public GuiViewport() {
        addChild(content);
    }

    public GuiComponent getContent() {
        return content;
    }

    public <T extends GuiComponent> T addContent(T child) {
        return content.addChild(child);
    }

    public void removeAllContent() {
        content.removeAllChildren();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.enableScissor(getGuiX(), getGuiY(), getGuiX() + properWidth, getGuiY() + properHeight);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.disableScissor();
    }

    @Override
    protected boolean allowChildHover(double mx, double my) {
        return contains(mx, my);
    }

    @Override
    public int getWidth() {
        return properWidth;
    }

    @Override
    public int getHeight() {
        return properHeight;
    }

    @Override
    public void validateSize() {
        super.validateSize();
        var minX = getGuiX();
        var minY = getGuiY();
        var maxX = minX + properWidth;
        var maxY = minY + properHeight;
        for (var child : content.getChildren()) {
            child.setClipped(child.getGuiY() > maxY || child.getGuiY() + child.getHeight() < minY
                    || child.getGuiX() > maxX || child.getGuiX() + child.getWidth() < minX);
        }
    }
}
