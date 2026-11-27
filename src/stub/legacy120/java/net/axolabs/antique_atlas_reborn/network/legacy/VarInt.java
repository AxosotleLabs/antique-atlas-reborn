package net.axolabs.antique_atlas_reborn.network.legacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

/** Бэкпорт net.minecraft.network.VarInt (1.20.2+). */
public final class VarInt {

    private VarInt() {
    }

    public static ByteBuf write(ByteBuf buf, int value) {
        new FriendlyByteBuf(buf).writeVarInt(value);
        return buf;
    }

    public static int read(ByteBuf buf) {
        return new FriendlyByteBuf(buf).readVarInt();
    }
}
