package net.axolabs.antique_atlas_reborn.network.legacy;

import net.minecraft.resources.ResourceLocation;

/** Бэкпорт CustomPacketPayload (1.20.5+) для 1.20.1: тип пакета = id канала. */
public interface CustomPacketPayload {

    Type<? extends CustomPacketPayload> type();

    static <B, T extends CustomPacketPayload> StreamCodec<B, T> codec(StreamMemberEncoder<B, T> encoder, StreamDecoder<B, T> decoder) {
        return StreamCodec.of((buf, value) -> encoder.encode(value, buf), decoder);
    }

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
