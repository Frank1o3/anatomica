package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.physics.LivingEntityLike;
import com.frank1o3.anatomica.client.physics.ClientLivingEntityAdapter;
import com.frank1o3.anatomica.networking.PlayerColliderSyncPacket;
import com.frank1o3.anatomica.physics.AnatomicaMovementColliders;
import com.frank1o3.anatomica.client.physics.SoftbodySolverTuning;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;

/**
 * Advances every locally-visible player's {@link ClientBodyPhysics} by one
 * tick, once
 * per client game tick. {@link BodyShapeAttachment} only reads/interpolates the
 * resulting
 * node state — the actual simulation step lives here, decoupled from rendering,
 * so
 * physics stays correct at a fixed tick rate regardless of render framerate.
 *
 * <p>
 * Only players with an actual synced
 * {@link com.frank1o3.anatomica.config.BodyConfig}
 * are ticked (via {@link EntityBodyData#has}) — a player nobody has ever synced
 * a
 * config for costs nothing here.
 */
public final class BodyPhysicsTicker {

    private static final float FIXED_DELTA_TIME = 1.0f / 20.0f;
    private static final ThreadLocal<float[]> COLLIDER_SCRATCH = ThreadLocal.withInitial(
            () -> new float[AnatomicaMovementColliders.MOVEMENT_BOX_VALUES]);
    private static final float[] NO_COLLIDERS = new float[0];
    private static final float[] LOCAL_COLLIDER_SNAPSHOT = new float[AnatomicaMovementColliders.MOVEMENT_BOX_VALUES];
    private static boolean localColliderSnapshotEnabled;

    private BodyPhysicsTicker() {
    }

    public static void register() {
        ClientTickEvents.START_CLIENT_TICK.register(BodyPhysicsTicker::sendColliderSnapshot);
        ClientTickEvents.END_CLIENT_TICK.register(BodyPhysicsTicker::onClientTick);
    }

    /** Send the last rendered pose before this tick's player movement packet. */
    private static void sendColliderSnapshot(Minecraft client) {
        if (client.level == null || client.player == null
                || !ClientPlayNetworking.canSend(PlayerColliderSyncPacket.TYPE)) return;
        if (localColliderSnapshotEnabled) {
            ClientPlayNetworking.send(new PlayerColliderSyncPacket(true, LOCAL_COLLIDER_SNAPSHOT));
        } else {
            ClientPlayNetworking.send(new PlayerColliderSyncPacket(false, NO_COLLIDERS));
        }
    }

    private static void onClientTick(Minecraft client) {
        if (client.level == null) {
            return;
        }
        Set<java.util.UUID> activeEntityIds = new HashSet<>();
        for (Player player : client.level.players()) {
            var uuid = player.getUUID();
            activeEntityIds.add(uuid);
            if (!EntityBodyData.INSTANCE.has(uuid)) {
                continue;
            }
            IBodyConfig config = EntityBodyData.INSTANCE.get(uuid);
            LivingEntityLike adapter = new ClientLivingEntityAdapter(player);
            ClientBodyPhysics physics = ClientBodyPhysics.get(uuid);
            physics.tick(FIXED_DELTA_TIME, adapter, config, client.level);
            boolean movementCollisionEnabled = SoftbodySolverTuning.movementColliders()
                    && config.gender() == com.frank1o3.anatomica.config.Gender.FEMALE && config.breastsEnabled();
            if (movementCollisionEnabled) {
                AnatomicaMovementColliders.register(player, uuid);
                float[] boxes = COLLIDER_SCRATCH.get();
                if (physics.writeMovementColliderBoxes(config, boxes)) {
                    AnatomicaMovementColliders.updateMovementBoxes(uuid, boxes);
                    if (player == client.player) {
                        System.arraycopy(boxes, 0, LOCAL_COLLIDER_SNAPSHOT, 0, boxes.length);
                        localColliderSnapshotEnabled = true;
                    }
                } else if (player == client.player) {
                    localColliderSnapshotEnabled = false;
                }
            } else {
                AnatomicaMovementColliders.unregister(player, uuid);
                if (player == client.player) localColliderSnapshotEnabled = false;
            }
        }
        ClientBodyPhysics.retainFor(activeEntityIds);
    }
}
