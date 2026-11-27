package net.axolabs.antique_atlas_reborn.network.legacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/** Бэкпорт ByteBufCodecs (1.20.5+) и кодеков ванильных типов для 1.20.1 — формат на проводе тот же. */
public final class ByteBufCodecs {
    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of(VarInt::write, VarInt::read);
    public static final StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(ByteBuf::writeDouble, ByteBuf::readDouble);
    public static final StreamCodec<ByteBuf, CompoundTag> COMPOUND_TAG = StreamCodec.of(
            (buf, tag) -> new FriendlyByteBuf(buf).writeNbt(tag), buf -> new FriendlyByteBuf(buf).readNbt());
    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(
            (buf, id) -> new FriendlyByteBuf(buf).writeResourceLocation(id), buf -> new FriendlyByteBuf(buf).readResourceLocation());
    public static final StreamCodec<ByteBuf, Component> COMPONENT = StreamCodec.of(
            (buf, c) -> new FriendlyByteBuf(buf).writeComponent(c), buf -> new FriendlyByteBuf(buf).readComponent());


    private ByteBufCodecs() {
    }

    public static <T> StreamCodec<ByteBuf, ResourceKey<T>> resourceKey(ResourceKey<? extends Registry<T>> registry) {
        return RESOURCE_LOCATION.map(id -> ResourceKey.create(registry, id), ResourceKey::location);
    }

    public static <T> StreamCodec<ByteBuf, T> idMapper(IntFunction<T> byId, ToIntFunction<T> toId) {
        return VAR_INT.map(byId::apply, toId::applyAsInt);
    }

    public static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
        return codec -> StreamCodec.of((buf, list) -> {
            VarInt.write(buf, list.size());
            for (var v : list) codec.encode(buf, v);
        }, buf -> {
            int size = VarInt.read(buf);
            var list = new ArrayList<V>(Math.min(size, 65536));
            for (int i = 0; i < size; i++) list.add(codec.decode(buf));
            return list;
        });
    }
}
