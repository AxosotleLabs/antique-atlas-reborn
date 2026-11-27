package net.axolabs.antique_atlas_reborn.network.legacy;

@FunctionalInterface
public interface StreamMemberEncoder<O, T> {
    void encode(T value, O output);
}
