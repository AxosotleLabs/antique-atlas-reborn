package net.axolabs.antique_atlas_reborn.ui.screen;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.ui.menu.MapTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class MapTableScreen extends AbstractContainerScreen<MapTableMenu> {
    private static final ResourceLocation TEXTURE = AntiqueAtlasReborn.prefix("textures/gui/map_table.png");


    private static final int WIDTH = 232;
    private static final int HEIGHT = 194;


    //? if >=26.1 {
    /*public MapTableScreen(MapTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    public void extractBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawBackground(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }
    *///?} else {
    public MapTableScreen(MapTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawBackground(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
    //?}

    private void drawBackground(GuiGraphics graphics) {
        GuiRender.blit(graphics, TEXTURE, leftPos - 3, topPos - 20, imageWidth, imageHeight, 0, 0, imageWidth, imageHeight, 256, 256);
    }
}
