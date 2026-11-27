package net.axolabs.antique_atlas_reborn.gui.base;

import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * Прокручиваемый вьюпорт. У горизонтального по краям рисуются стрелки.
 */
public class GuiScrollBox extends GuiComponent {
    private static final int ARROW_SIZE = 16;
    private static final int ARROW_TEXTURE_WIDTH = 32;
    private static final int ARROW_TEXTURE_HEIGHT = 64;

    private final GuiViewport viewport = new GuiViewport();
    private final boolean vertical;
    private final int scrollStep;
    private int scrollPos;


    public GuiScrollBox(boolean vertical, int scrollStep) {
        this.vertical = vertical;
        this.scrollStep = scrollStep;
        addChild(viewport);
    }

    public GuiViewport getViewport() {
        return viewport;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (vertical) return;
        if (scrollPos > 0) renderArrow(graphics, mouseX, mouseY, true);
        if (scrollPos < getMaxScroll()) renderArrow(graphics, mouseX, mouseY, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!vertical && button == 0) {
            if (scrollPos > 0 && clickArrow(mx, my, true)) return true;
            if (scrollPos < getMaxScroll() && clickArrow(mx, my, false)) return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (hovered && dy != 0 && getMaxScroll() > 0) {
            doSetScrollPos(scrollPos + (dy > 0 ? -scrollStep : scrollStep));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    /** Принудительно валидирует размеры, поэтому работает и прямо из init(). */
    public void setScrollPos(int pos) {
        viewport.getContent().validateSize();
        viewport.validateSize();
        validateSize();
        doSetScrollPos(pos);
    }

    private void doSetScrollPos(int pos) {
        scrollPos = Math.max(0, Math.min(pos, getMaxScroll()));
        var content = viewport.getContent();
        if (vertical) {
            content.setRelativeCoords(content.getRelativeX(), -scrollPos);
        } else {
            content.setRelativeCoords(-scrollPos, content.getRelativeY());
        }
    }

    private int getMaxScroll() {
        return vertical
                ? viewport.contentHeight - viewport.getHeight()
                : viewport.contentWidth - viewport.getWidth();
    }

    private int arrowX(boolean prev) {
        return prev ? getGuiX() - ARROW_SIZE : getGuiX() + getWidth();
    }

    private int arrowY() {
        return getGuiY() + (getHeight() - ARROW_SIZE) / 2;
    }

    private static boolean inArrow(double mx, double my, int x, int y) {
        return mx >= x && mx < x + ARROW_SIZE && my >= y && my < y + ARROW_SIZE;
    }

    private void renderArrow(GuiGraphics graphics, int mouseX, int mouseY, boolean prev) {
        var x = arrowX(prev);
        var y = arrowY();
        var u = prev ? 0 : ARROW_SIZE;
        var v = ARROW_SIZE + (inArrow(mouseX, mouseY, x, y) ? ARROW_SIZE * 2 : 0);
        GuiRender.blit(graphics, Textures.GUI_ARROW.getTexture(), x, y, ARROW_SIZE, ARROW_SIZE, u, v, ARROW_SIZE, ARROW_SIZE, ARROW_TEXTURE_WIDTH, ARROW_TEXTURE_HEIGHT);
    }

    private boolean clickArrow(double mx, double my, boolean prev) {
        if (!inArrow(mx, my, arrowX(prev), arrowY())) return false;
        var steps = (int) Math.round((double) viewport.getWidth() / scrollStep);
        doSetScrollPos(scrollPos + steps * scrollStep * (prev ? -1 : 1));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }
}
