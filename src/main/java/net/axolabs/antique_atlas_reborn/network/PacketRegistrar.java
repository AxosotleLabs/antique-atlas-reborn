package net.axolabs.antique_atlas_reborn.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Регистрация пакетов; реализуется лоадером (NeoForge PayloadRegistrar, Fabric Networking API). */
public interface PacketRegistrar {

    <T extends CustomPacketPayload> PacketRegistrar playToServer(CustomPacketPayload.Type<T> type,
                                                                 StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                 Handler<T> handler);

    <T extends CustomPacketPayload> PacketRegistrar playToClient(CustomPacketPayload.Type<T> type,
                                                                 StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                 Handler<T> handler);

    @FunctionalInterface
    interface Handler<T> {
        void handle(T packet, PacketContext context);
    }
}
