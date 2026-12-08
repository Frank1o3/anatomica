package com.frank1o3.anatomica.networking;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.physics.AnatomicaMovementColliders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Local-space articulated player bounds used by the authoritative movement solver. */
public record PlayerColliderSyncPacket(boolean enabled, float[] boxes) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerColliderSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(Anatomica.MOD_ID, "player_collider_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerColliderSyncPacket> CODEC = StreamCodec.of(
            PlayerColliderSyncPacket::encode, PlayerColliderSyncPacket::decode);

    public PlayerColliderSyncPacket {
        boxes = boxes.clone();
        if (enabled && boxes.length != AnatomicaMovementColliders.MOVEMENT_BOX_VALUES) {
            throw new IllegalArgumentException("Expected " + AnatomicaMovementColliders.MOVEMENT_BOX_VALUES + " collider values");
        }
        if (!enabled && boxes.length != 0) throw new IllegalArgumentException("Disabled collider packet must be empty");
    }

    @Override public float[] boxes() { return boxes.clone(); }

    private static void encode(RegistryFriendlyByteBuf buffer, PlayerColliderSyncPacket packet) {
        buffer.writeBoolean(packet.enabled);
        if (!packet.enabled) return;
        for (float value : packet.boxes) buffer.writeFloat(value);
    }

    private static PlayerColliderSyncPacket decode(RegistryFriendlyByteBuf buffer) {
        if (!buffer.readBoolean()) return new PlayerColliderSyncPacket(false, new float[0]);
        float[] boxes = new float[AnatomicaMovementColliders.MOVEMENT_BOX_VALUES];
        for (int i = 0; i < boxes.length; i++) boxes[i] = buffer.readFloat();
        return new PlayerColliderSyncPacket(true, boxes);
    }

    @Override public Type<PlayerColliderSyncPacket> type() { return TYPE; }
}
