package net.axolabs.antique_atlas_reborn.register;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.marker.MarkerType;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class MarkerRegistries {

    public static final ResourceKey<Registry<MarkerType>> MARKER_REGISTRY_KEY =
            ResourceKey.createRegistryKey(AntiqueAtlasReborn.prefix("markers"));

    public static final Registry<MarkerType> MARKER_REGISTRY =
            Platform.createRegistry(MARKER_REGISTRY_KEY, AntiqueAtlasReborn.prefix("red_x_small"), 256);

    public static final RegistryEntry<MarkerType> BED = marker("bed");
    public static final RegistryEntry<MarkerType> BRUSH = marker("brush");
    public static final RegistryEntry<MarkerType> DIAMOND = marker("diamond");
    public static final RegistryEntry<MarkerType> PICKAXE = marker("pickaxe");
    public static final RegistryEntry<MarkerType> POINT = marker("point");
    public static final RegistryEntry<MarkerType> RED_X_LARGE = marker("red_x_large");
    public static final RegistryEntry<MarkerType> RED_X_SMALL = marker("red_x_small");
    public static final RegistryEntry<MarkerType> SCROLL = marker("scroll");
    public static final RegistryEntry<MarkerType> SKULL = marker("skull");
    public static final RegistryEntry<MarkerType> STUCK_SWORD = marker("stuck_sword");
    public static final RegistryEntry<MarkerType> SWORD = marker("sword");
    public static final RegistryEntry<MarkerType> TOWER = marker("tower");

    public static void register() {
    }

    /** Ищет тип по id реестра, иначе по иконке (старый формат); по умолчанию — RED_X_SMALL. */
    public static MarkerType getMarkerType(@Nullable ResourceLocation typeId) {
        if (typeId == null) return RED_X_SMALL.get();
        //? if >=1.21.2 {
        /*if (MARKER_REGISTRY.containsKey(typeId)) return MARKER_REGISTRY.getValue(typeId);
        *///?} else {
        if (MARKER_REGISTRY.containsKey(typeId)) return MARKER_REGISTRY.get(typeId);
        //?}
        for (var t : MARKER_REGISTRY) {
            if (typeId.equals(t.getIcon())) return t;
        }
        return RED_X_SMALL.get();
    }

    public static ResourceLocation markerPrefix(String markerName) {
        return AntiqueAtlasReborn.prefix("textures/gui/markers/" + markerName + ".png");
    }

    private static RegistryEntry<MarkerType> marker(String name) {
        return Platform.register(MARKER_REGISTRY_KEY, name, () -> new MarkerType(markerPrefix(name + "_accent"), markerPrefix(name)));
    }

}
