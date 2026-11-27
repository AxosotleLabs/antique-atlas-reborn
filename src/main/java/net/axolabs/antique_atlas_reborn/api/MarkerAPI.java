package net.axolabs.antique_atlas_reborn.api;

import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Метки атласов. marker — id типа в реестре MarkerRegistries (старый путь текстуры иконки тоже принимается).
 * x/z — блочные координаты.
 */
public interface MarkerAPI {

    /** С клиента — только если игрок держит этот атлас. Возвращает null на клиенте или при ошибке. */
    @Nullable
    Marker putMarker(@NotNull Level world, boolean visibleAhead, int atlasID, ResourceLocation marker, Component label, int x, int z, int color);

    /** Метка во всех атласах. Только сервер. */
    @Nullable
    Marker putGlobalMarker(@NotNull Level world, boolean visibleAhead, ResourceLocation marker, Component label, int x, int z, int color);

    void deleteMarker(@NotNull Level world, int atlasID, int markerID);

    /** Только сервер. */
    void deleteGlobalMarker(@NotNull Level world, int markerID);
}
