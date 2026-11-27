package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.network.PacketRegistrar;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Клиентская сторона: обработчики S2C-пакетов (типы уже зарегистрированы {@link FabricPacketRegistrar}). */
public class FabricClientPacketRegistrar implements PacketRegistrar {

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToServer(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        return this;
    }

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToClient(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        //? if >=1.20.5 {
        ClientPlayNetworking.registerGlobalReceiver(type, (packet, context) ->
                handler.handle(packet, new FabricPacketContext(context.player(), context.client())));
        //?} else {
        /*ClientPlayNetworking.registerGlobalReceiver(type.id(), (client, listener, buf, sender) ->
                handler.handle(codec.decode(new RegistryFriendlyByteBuf(buf)), new FabricPacketContext(client.player, client)));
        *///?}
        return this;
    }
}
