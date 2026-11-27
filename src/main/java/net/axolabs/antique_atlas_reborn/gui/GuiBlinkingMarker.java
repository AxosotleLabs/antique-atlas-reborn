package net.axolabs.antique_atlas_reborn.gui;

import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.gui.base.GuiComponent;
import net.axolabs.antique_atlas_reborn.marker.MarkerType;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;

/**
 * Мигающая иконка метки на месте, где её ставят.
 */
public class GuiBlinkingMarker extends GuiComponent {
    private static final long BLINK_TIME = 500;
    private static final float INVISIBLE_ALPHA = 0.25f;

    private @Nullable ITexture texture;
    private @Nullable ITexture textureAccent;
    private int color;
    private long lastBlinkTime;
    private boolean visible;


    public void setMarker(MarkerType type, int color) {
        this.texture = type.getTexture();
        this.textureAccent = type.getTextureAccent();
        this.color = color;
        setSize(GuiAtlas.MARKER_SIZE, GuiAtlas.MARKER_SIZE);
        lastBlinkTime = 0;
        visible = false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (texture == null) return;
        var now = Util.getMillis();
        if (lastBlinkTime + BLINK_TIME < now) {
            lastBlinkTime = now;
            visible = !visible;
        }
        GuiRender.enableBlend();
        GuiRender.color(1, 1, 1, visible ? 1 : INVISIBLE_ALPHA);
        texture.draw(graphics, getGuiX(), getGuiY(), getWidth(), getHeight());
        if (textureAccent != null) {
            GuiRender.color(ColorUtil.red(color) / 255f, ColorUtil.green(color) / 255f,
                    ColorUtil.blue(color) / 255f, 1);
            textureAccent.draw(graphics, getGuiX(), getGuiY(), getWidth(), getHeight());
        }
        GuiRender.color(1, 1, 1, 1);
        GuiRender.disableBlend();
    }
}
