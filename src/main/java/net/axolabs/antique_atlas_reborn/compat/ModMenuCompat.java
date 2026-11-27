package net.axolabs.antique_atlas_reborn.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.axolabs.antique_atlas_reborn.ui.screen.AtlasConfigScreen;

/** Кнопка настроек в Mod Menu (Fabric). Точка входа modmenu в fabric.mod.json; без Mod Menu класс не грузится. */
public final class ModMenuCompat implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return AtlasConfigScreen::new;
    }
}
