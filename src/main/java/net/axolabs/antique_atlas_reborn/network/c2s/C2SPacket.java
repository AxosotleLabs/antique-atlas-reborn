package net.axolabs.antique_atlas_reborn.network.c2s;

import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface C2SPacket extends CustomPacketPayload {

    default void send() {
        Platform.sendToServer(this);
    }
}
