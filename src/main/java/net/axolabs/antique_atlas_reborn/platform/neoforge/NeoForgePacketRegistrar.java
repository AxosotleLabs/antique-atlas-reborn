package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.PacketRegistrar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public record NeoForgePacketRegistrar(PayloadRegistrar registrar) implements PacketRegistrar {

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToServer(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        registrar.playToServer(type, codec, (packet, context) -> handler.handle(packet, new Context(context)));
        return this;
    }

    @Override
    public <T extends CustomPacketPayload> PacketRegistrar playToClient(CustomPacketPayload.Type<T> type,
                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                        Handler<T> handler) {
        registrar.playToClient(type, codec, (packet, context) -> handler.handle(packet, new Context(context)));
        return this;
    }

    private record Context(IPayloadContext context) implements PacketContext {

        @Override
        public Player player() {
            return context.player();
        }

        @Override
        public void enqueueWork(Runnable work) {
            context.enqueueWork(work);
        }
    }
}
