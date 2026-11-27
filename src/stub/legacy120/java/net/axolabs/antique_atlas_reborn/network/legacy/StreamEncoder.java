package net.axolabs.antique_atlas_reborn.network.legacy;

@FunctionalInterface
public interface StreamEncoder<O, T> {
    void encode(O output, T value);
}
