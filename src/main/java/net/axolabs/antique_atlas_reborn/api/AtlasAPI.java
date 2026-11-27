package net.axolabs.antique_atlas_reborn.api;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.axolabs.antique_atlas_reborn.api.impl.MarkerApiImpl;
import net.axolabs.antique_atlas_reborn.api.impl.TileApiImpl;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class AtlasAPI {
    private static final int VERSION = 5;
    private static final TileAPI TILES = new TileApiImpl();
    private static final MarkerAPI MARKERS = new MarkerApiImpl();


    public static int getVersion() {
        return VERSION;
    }

    public static Item getAtlasItem() {
        return ItemRegistries.ATLAS.get();
    }

    public static TileAPI getTileAPI() {
        return TILES;
    }

    public static MarkerAPI getMarkerAPI() {
        return MARKERS;
    }

    /** id всех атласов в инвентаре, второй руке и Curios-слоте. */
    public static IntSet getPlayerAtlases(Player player) {
        var set = new IntOpenHashSet();
        for (var stack : inventoryItems(player)) {
            if (isAtlas(stack)) set.add(AtlasItem.getAtlasID(stack));
        }
        if (isAtlas(player.getOffhandItem())) set.add(AtlasItem.getAtlasID(player.getOffhandItem()));
        var curios = AccessoryUtil.findSlotAtlas(player);
        if (isAtlas(curios)) set.add(AtlasItem.getAtlasID(curios));
        return set;
    }

    /** Есть ли у игрока атлас с этим id (инвентарь, вторая рука, Curios). */
    public static boolean hasAtlas(Player player, int atlasId) {
        for (var stack : inventoryItems(player)) {
            if (isAtlas(stack, atlasId)) return true;
        }
        if (isAtlas(player.getOffhandItem(), atlasId)) return true;
        return isAtlas(AccessoryUtil.findSlotAtlas(player), atlasId);
    }

    private static boolean isAtlas(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof AtlasItem;
    }

    private static boolean isAtlas(ItemStack stack, int atlasId) {
        return isAtlas(stack) && AtlasItem.getAtlasID(stack) == atlasId;
    }

    /** Основной инвентарь и хотбар (без брони и второй руки). */
    private static java.util.List<ItemStack> inventoryItems(Player player) {
        //? if >=1.21.5 {
        /*return player.getInventory().getNonEquipmentItems();
        *///?} else {
        return player.getInventory().items;
        //?}
    }
}
