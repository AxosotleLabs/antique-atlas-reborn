package net.axolabs.antique_atlas_reborn.client;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.client.texture.IconTexture;
import net.axolabs.antique_atlas_reborn.client.texture.Texture;
import net.axolabs.antique_atlas_reborn.texture.ITexture;

public final class Textures {
    private static final String GUI = "textures/gui/";
    private static final String GUI_ICONS = GUI + "icons/";
    private static final String GUI_SCALEBAR = GUI + "scalebar/";
    private static final String GUI_MINIMAP = GUI + "minimap/";

    public static final ITexture
            BOOK = gui("book.png", 310, 218),
            BOOK_FRAME = gui("book_frame.png", 310, 218),
            BOOK_FRAME_NARROW = gui("book_frame_narrow.png", 310, 218),
            BTN_POSITION = gui("position.png", 24, 24),
            BOOKMARKS = gui("bookmark_right.png", 24, 36),
            BOOKMARKS_LEFT = gui("bookmark_left.png", 24, 36),
            BOOKMARKS_BOTTOM = gui("bookmark_bottom.png", 36, 24),
            // малая закладка слоя пещер и её иконка
            BOOKMARKS_BOTTOM_SMALL = gui("bookmark_bottom_small.png", 24, 16),
            ICON_CAVES = gui("icons/caves.png", 10, 10),
            PLAYER = gui("player.png", 7, 8),
            SCROLLBAR_HOR = gui("scrollbar_hor.png", 8, 7),
            SCROLLBAR_VER = gui("scrollbar_ver.png", 7, 8),
            ERASER = gui("eraser.png", 24, 24),
            RULER = gui("ruler.png", 24, 36),
            GUI_ARROW = gui("arrow.png", 32, 64),
            COMPASS_ROSE = gui("compass_rose.png", 19, 19),

            SCALEBAR_4 = scaleBar("scalebar_4.png"),
            SCALEBAR_8 = scaleBar("scalebar_8.png"),
            SCALEBAR_16 = scaleBar("scalebar_16.png"),
            SCALEBAR_32 = scaleBar("scalebar_32.png"),
            SCALEBAR_64 = scaleBar("scalebar_64.png"),
            SCALEBAR_128 = scaleBar("scalebar_128.png"),
            SCALEBAR_256 = scaleBar("scalebar_256.png"),
            SCALEBAR_512 = scaleBar("scalebar_512.png"),

            ICON_ADD_MARKER = icon("add_marker.png"),
            ICON_DELETE_MARKER = icon("del_marker.png"),
            ICON_POS_MARKER = icon("player_marker.png"),
            ICON_SHOW_MARKERS = icon("show_markers.png"),
            ICON_HIDE_MARKERS = icon("hide_markers.png"),
            // поворот диорамы
            ICON_TURN_MAP = icon("turn_map.png");

    // HUD-миникарта, рисуется квадами через RenderType, поэтому тип — Texture
    public static final Texture
            MINIMAP_PAPER = minimap("paper.png", 128, 128),
            MINIMAP_FRAME = minimap("frame.png", 48, 48),
            MINIMAP_RIM = minimap("rim.png", 256, 10),
            MINIMAP_LABEL = minimap("label.png", 32, 12);


    private Textures() {
    }

    private static ITexture gui(String fileName, int width, int height) {
        return new Texture(AntiqueAtlasReborn.prefix(GUI + fileName), width, height);
    }

    private static Texture minimap(String fileName, int width, int height) {
        return new Texture(AntiqueAtlasReborn.prefix(GUI_MINIMAP + fileName), width, height);
    }

    private static ITexture scaleBar(String fileName) {
        return new Texture(AntiqueAtlasReborn.prefix(GUI_SCALEBAR + fileName), 20, 8);
    }

    private static ITexture icon(String fileName) {
        return new IconTexture(AntiqueAtlasReborn.prefix(GUI_ICONS + fileName));
    }
}
