package net.axolabs.antique_atlas_reborn.platform.forge;

import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.PacketRegistrar;
import net.axolabs.antique_atlas_reborn.network.PacketRegistries;
import net.axolabs.antique_atlas_reborn.network.legacy.CustomPacketPayload;
import net.axolabs.antique_atlas_reborn.network.legacy.RegistryFriendlyByteBuf;
import net.axolabs.antique_atlas_reborn.network.legacy.StreamCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.event.EventNetworkChannel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Пакеты на Forge 1.20.1: у каждого типа свой канал событий (id канала = id типа), тело — кодек пакета.
 * Общая регистрация (client = false) создаёт каналы и серверные обработчики, клиентская — обработчики S2C.
 */
public record ForgePacketRegistrar(boolean client) implements PacketRegistrar {
    private static final Map<ResourceLocation, EventNetworkChannel> CHANNELS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, StreamCodec<? super RegistryFriendlyByteBuf, ?>> CODECS = new ConcurrentHashMap<>();


    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToServer(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        var channel = channel(type, codec);
        if (!client) channel.addListener((NetworkEvent.ClientCustomPayloadEvent event) -> receive(event, codec, handler, event.getSource().get().getSender()));
        return this;
    }

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToClient(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        var channel = channel(type, codec);
        if (client) channel.addListener((NetworkEvent.ServerCustomPayloadEvent event) -> receive(event, codec, handler, Minecraft.getInstance().player));
        return this;
    }

    @SuppressWarnings("unchecked")
    static void encode(CustomPacketPayload payload, FriendlyByteBuf buf) {
        var codec = (StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload>) CODECS.get(payload.type().id());
        if (codec == null) throw new IllegalStateException("Unregistered packet " + payload.type().id());
        codec.encode(new RegistryFriendlyByteBuf(buf), payload);
    }

    private static EventNetworkChannel channel(CustomPacketPayload.Type<?> type, StreamCodec<? super RegistryFriendlyByteBuf, ?> codec) {
        CODECS.put(type.id(), codec);
        return CHANNELS.computeIfAbsent(type.id(), id -> NetworkRegistry.newEventChannel(id,
                () -> PacketRegistries.VERSION, PacketRegistries.VERSION::equals, PacketRegistries.VERSION::equals));
    }

    private static <T> void receive(NetworkEvent event, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler, Player player) {
        var payload = event.getPayload();
        if (payload == null || player == null) return;
        var context = event.getSource().get();
        var packet = codec.decode(new RegistryFriendlyByteBuf(payload));
        handler.handle(packet, new PacketContext() {
            @Override
            public Player player() {
                return player;
            }

            @Override
            public void enqueueWork(Runnable work) {
                context.enqueueWork(work);
            }
        });
        context.setPacketHandled(true);
    }
}
