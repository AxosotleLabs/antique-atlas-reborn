package net.axolabs.antique_atlas_reborn.event;

import com.mojang.blaze3d.platform.InputConstants;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.minimap.MinimapRenderer;
import net.axolabs.antique_atlas_reborn.gui.GuiMarkerFinalizer;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.ui.screen.AtlasScreen;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.List;

public final class KeybindsHandler {
    //? if >=1.21.9 && fabric {
    /*public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(AntiqueAtlasReborn.prefix("atlas"));
    *///?} elif >=1.21.9 {
    /*public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(AntiqueAtlasReborn.prefix("atlas"));
    *///?} else {
    public static final String CATEGORY = "key.categories." + AntiqueAtlasReborn.MODID;
    //?}

    public static final KeyMapping OPEN_ATLAS = new KeyMapping("key." + AntiqueAtlasReborn.MODID + ".open_atlas", InputConstants.KEY_M, CATEGORY);
    public static final KeyMapping MINIMAP_ZOOM_IN = new KeyMapping("key." + AntiqueAtlasReborn.MODID + ".minimap_zoom_in", InputConstants.KEY_EQUALS, CATEGORY);
    public static final KeyMapping MINIMAP_ZOOM_OUT = new KeyMapping("key." + AntiqueAtlasReborn.MODID + ".minimap_zoom_out", InputConstants.KEY_MINUS, CATEGORY);
    public static final KeyMapping TOGGLE_MINIMAP = new KeyMapping("key." + AntiqueAtlasReborn.MODID + ".toggle_minimap", InputConstants.KEY_N, CATEGORY);
    public static final KeyMapping QUICK_MARKER = new KeyMapping("key." + AntiqueAtlasReborn.MODID + ".quick_marker", InputConstants.KEY_B, CATEGORY);

    public static final List<KeyMapping> KEYS = List.of(OPEN_ATLAS, MINIMAP_ZOOM_IN, MINIMAP_ZOOM_OUT, TOGGLE_MINIMAP, QUICK_MARKER);


    private KeybindsHandler() {
    }

    public static void onClientTick() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        handleMinimapKeys();
        if (QUICK_MARKER.consumeClick()) {
            while (QUICK_MARKER.consumeClick()) ;
            openQuickMarker(mc);
            return;
        }
        if (!OPEN_ATLAS.consumeClick()) return;

        var atlas = AccessoryUtil.findAtlas(mc.player);
        if (!atlas.isEmpty()) AtlasScreen.openAtlasGUI(atlas);
    }

    /** Метка на месте игрока без открытия атласа — только для атласа в слоте Curios / Accessories. */
    private static void openQuickMarker(Minecraft mc) {
        var player = mc.player;
        if (player == null) return;
        var atlas = AccessoryUtil.findSlotAtlas(player);
        if (atlas.isEmpty()) return;

        var screen = new GuiMarkerFinalizer(finalizer -> {
        });
        screen.setMarkerData(player.level(), AtlasItem.getAtlasID(atlas), player.getBlockX(), player.getBlockZ());
        mc.setScreen(screen);
    }

    /** Несколько нажатий за тик складываются, конфиг пишется один раз. */
    private static void handleMinimapKeys() {
        var zoom = 0;
        while (MINIMAP_ZOOM_IN.consumeClick()) zoom++;
        while (MINIMAP_ZOOM_OUT.consumeClick()) zoom--;
        if (zoom != 0) MinimapRenderer.zoom(zoom);
        var toggle = false;
        while (TOGGLE_MINIMAP.consumeClick()) toggle = !toggle;
        if (toggle) MinimapRenderer.toggle();
    }
}
