package net.axolabs.antique_atlas_reborn.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.VarInt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

// zigzag-VarInt: отрицательные координаты занимают столько же байт, сколько положительные
public final class PacketCodecs {

    private PacketCodecs() {
    }

    public static void writeSignedVarInt(ByteBuf buf, int value) {
        VarInt.write(buf, (value << 1) ^ (value >> 31));
    }

    public static int readSignedVarInt(ByteBuf buf) {
        int raw = VarInt.read(buf);
        return (raw >>> 1) ^ -(raw & 1);
    }

    /** Список: VarInt-длина и элементы — как FriendlyByteBuf.writeCollection (её нет с 26.3). */
    public static <T> void writeList(FriendlyByteBuf buf, Collection<T> items, BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeVarInt(items.size());
        for (var item : items) writer.accept(buf, item);
    }

    public static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
        int size = buf.readVarInt();
        var list = new ArrayList<T>(Math.min(size, 65536));
        for (int i = 0; i < size; i++) list.add(reader.apply(buf));
        return list;
    }
}
