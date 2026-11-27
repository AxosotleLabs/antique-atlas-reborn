package net.axolabs.antique_atlas_reborn.network.legacy;

@FunctionalInterface
public interface StreamDecoder<I, T> {
    T decode(I input);
}
