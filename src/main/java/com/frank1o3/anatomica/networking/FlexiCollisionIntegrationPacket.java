package com.frank1o3.anatomica.networking;

import com.frank1o3.anatomica.Anatomica;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client preference controlling whether this player's Anatomica integration is requested. */
public record FlexiCollisionIntegrationPacket(boolean enabled) implements CustomPacketPayload {
    public static final Type<FlexiCollisionIntegrationPacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(Anatomica.MOD_ID, "flexi_collision_integration"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FlexiCollisionIntegrationPacket> CODEC = StreamCodec.of(
            (buffer, packet) -> buffer.writeBoolean(packet.enabled),
            buffer -> new FlexiCollisionIntegrationPacket(buffer.readBoolean()));

    @Override
    public Type<FlexiCollisionIntegrationPacket> type() {
        return TYPE;
    }
}
