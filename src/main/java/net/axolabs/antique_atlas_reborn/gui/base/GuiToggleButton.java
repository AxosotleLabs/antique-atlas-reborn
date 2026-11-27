package net.axolabs.antique_atlas_reborn.gui.base;

public class GuiToggleButton extends GuiComponentButton {
    private boolean selected;


    public void setSelected(boolean value) {
        selected = value;
    }

    public boolean isSelected() {
        return selected;
    }

    @Override
    protected void onClick() {
        selected = !selected;
        super.onClick();
    }
}
