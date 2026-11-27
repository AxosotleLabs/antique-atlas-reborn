package net.axolabs.antique_atlas_reborn.register;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.item.EmptyAtlasItem;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public class ItemRegistries {

    public static final RegistryEntry<Item> EMPTY_ATLAS = Platform.register(Registries.ITEM, "empty_atlas",
            () -> new EmptyAtlasItem(properties("empty_atlas")));

    public static final RegistryEntry<Item> ATLAS = Platform.register(Registries.ITEM, "atlas",
            () -> new AtlasItem(properties("atlas").stacksTo(1)));

    public static final ResourceKey<CreativeModeTab> CREATIVE_TAB = CreativeModeTabs.TOOLS_AND_UTILITIES;

    public static void register() {
    }

    /** Свойства предмета; с 1.21.2 предмет должен знать свой id ещё до регистрации. */
    public static Item.Properties properties(String name) {
        //? if >=1.21.2 {
        /*return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, AntiqueAtlasReborn.prefix(name)));
        *///?} else {
        return new Item.Properties();
        //?}
    }

    /** Содержимое вкладки {@link #CREATIVE_TAB}; лоадер вызывает при её сборке. */
    public static void addCreativeTabItems(Consumer<ItemStack> output) {
        output.accept(new ItemStack(EMPTY_ATLAS.get()));
        output.accept(new ItemStack(BlockRegistries.MAP_TABLE.get()));
    }

}
