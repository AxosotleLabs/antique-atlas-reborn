package net.axolabs.antique_atlas_reborn.register;

import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.axolabs.antique_atlas_reborn.ui.menu.MapTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

public class MenuRegistries {

    public static final RegistryEntry<MenuType<MapTableMenu>> MAP_TABLE_MENU = Platform.register(Registries.MENU, "map_table_menu",
            () -> Platform.createMenuType(MapTableMenu::new));

    public static void register() {
    }

}
