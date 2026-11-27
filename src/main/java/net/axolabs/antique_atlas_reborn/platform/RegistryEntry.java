package net.axolabs.antique_atlas_reborn.platform;

import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** Зарегистрированный объект: на NeoForge за ним DeferredHolder, на Fabric — уже созданное значение. */
public final class RegistryEntry<T> implements Supplier<T> {
    private final ResourceLocation id;
    private final Supplier<T> value;


    public RegistryEntry(ResourceLocation id, Supplier<T> value) {
        this.id = id;
        this.value = value;
    }

    @Override
    public T get() {
        return value.get();
    }

    public ResourceLocation getId() {
        return id;
    }
}
