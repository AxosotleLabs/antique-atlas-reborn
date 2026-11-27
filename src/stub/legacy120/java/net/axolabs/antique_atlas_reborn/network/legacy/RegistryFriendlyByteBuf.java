package net.axolabs.antique_atlas_reborn.network.legacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

/** На 1.20.1 доступа к реестрам в буфере нет — это просто FriendlyByteBuf. */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {

    public RegistryFriendlyByteBuf(ByteBuf buf) {
        super(buf);
    }
}
