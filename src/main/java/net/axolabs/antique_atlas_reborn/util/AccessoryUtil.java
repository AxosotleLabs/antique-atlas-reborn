package net.axolabs.antique_atlas_reborn.util;

import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Поиск атласа у игрока. Слот атласа даёт Curios (NeoForge), Accessories или Trinkets (Fabric);
 * все необязательны: без них слот просто не учитывается.
 */
public final class AccessoryUtil {
    public static final String CURIOS = "curios";
    public static final String ACCESSORIES = "accessories";
    // с 26.x компат собран под Trinkets Updated 4.x (eu.pb4); его же id "trinkets" занимают форки со старым API
    //? if >=26.1 {
    /*public static final String TRINKETS = "trinkets_updated";
    *///?} else {
    public static final String TRINKETS = "trinkets";
    //?}
    public static final String ATLAS_SLOT = "atlas";


    private AccessoryUtil() {
    }

    /**
     * Атлас игрока по приоритету: главная рука, вторая рука, слот атласа.
     */
    public static ItemStack findAtlas(Player player) {
        var main = player.getMainHandItem();
        if (isAtlas(main)) return main;
        var off = player.getOffhandItem();
        if (isAtlas(off)) return off;
        return findSlotAtlas(player);
    }

    public static ItemStack findSlotAtlas(Player player) {
        return Platform.findSlotAtlas(player);
    }

    public static boolean isAtlas(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ItemRegistries.ATLAS.get());
    }
}
