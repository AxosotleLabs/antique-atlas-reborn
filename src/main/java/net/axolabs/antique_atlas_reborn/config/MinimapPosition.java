package net.axolabs.antique_atlas_reborn.config;

/** Угол экрана, к которому прижата HUD-миникарта. */
public enum MinimapPosition {
    TOP_LEFT(true, true),
    TOP_RIGHT(true, false),
    BOTTOM_LEFT(false, true),
    BOTTOM_RIGHT(false, false);

    private final boolean top;
    private final boolean left;


    MinimapPosition(boolean top, boolean left) {
        this.top = top;
        this.left = left;
    }

    public boolean isTop() { return top; }
    public boolean isLeft() { return left; }
}
