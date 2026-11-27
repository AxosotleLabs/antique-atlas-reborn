package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.network.PacketRegistrar;
//? if >=1.20.5 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
//?}
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Общая сторона: типы всех пакетов и серверные обработчики. Клиентские — {@link FabricClientPacketRegistrar}. */
public class FabricPacketRegistrar implements PacketRegistrar {

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToServer(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        //? if >=1.20.5 {
        PayloadTypeRegistry.playC2S().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (packet, context) ->
                handler.handle(packet, new FabricPacketContext(context.player(), context.server())));
        //?} else {
        /*CODECS.put(type.id(), codec);
        ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, listener, buf, sender) ->
                handler.handle(codec.decode(new RegistryFriendlyByteBuf(buf)), new FabricPacketContext(player, server)));
        *///?}
        return this;
    }

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToClient(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        //? if >=1.20.5 {
        PayloadTypeRegistry.playS2C().register(type, codec);
        //?} else {
        /*CODECS.put(type.id(), codec);
        *///?}
        return this;
    }

    // до 1.20.5 у Fabric нет типов пакетов: отправка по id канала и кодеку типа
    //? if <1.20.5 {
    /*static final java.util.Map<net.minecraft.resources.ResourceLocation, StreamCodec<? super RegistryFriendlyByteBuf, ?>> CODECS =
            new java.util.concurrent.ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    static net.minecraft.network.FriendlyByteBuf encode(CustomPacketPayload payload) {
        var codec = (StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload>) CODECS.get(payload.type().id());
        if (codec == null) throw new IllegalStateException("Unregistered packet " + payload.type().id());
        var buf = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        codec.encode(buf, payload);
        return buf;
    }
    *///?}
}
