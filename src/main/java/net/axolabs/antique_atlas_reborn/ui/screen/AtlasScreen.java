package net.axolabs.antique_atlas_reborn.ui.screen;

import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.gui.GuiAtlas;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class AtlasScreen {
    private static @Nullable GuiAtlas guiAtlas;


    private AtlasScreen() {
    }

    public static GuiAtlas getAtlasGUI() {
        if (guiAtlas == null) {
            guiAtlas = new GuiAtlas();
            guiAtlas.setMapScale(AtlasConfig.DEFAULT_SCALE.get());
        }
        return guiAtlas;
    }

    public static void openAtlasGUI(ItemStack stack) {
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) return;
        mc.setScreen(getAtlasGUI().prepareToOpen(stack));
    }

    public static void onLoggingOut() {
        guiAtlas = null;
    }
}
