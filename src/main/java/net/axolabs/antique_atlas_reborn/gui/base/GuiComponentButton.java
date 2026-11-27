package net.axolabs.antique_atlas_reborn.gui.base;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class GuiComponentButton extends GuiComponent {
    private final List<Runnable> listeners = new ArrayList<>();


    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && hovered) {
            onClick();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    protected void onClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        for (var listener : listeners) listener.run();
    }
}
