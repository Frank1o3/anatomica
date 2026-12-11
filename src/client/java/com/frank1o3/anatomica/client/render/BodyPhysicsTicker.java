package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.physics.LivingEntityLike;
import com.frank1o3.anatomica.client.physics.ClientLivingEntityAdapter;
import com.frank1o3.anatomica.client.integration.FlexiCollisionBridge;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.client.physics.SoftbodySolverTuning;
import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelFactory;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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
    private static final int BREAST_VERTEX_VALUES = com.frank1o3.anatomica.client.physics.SoftbodyGridLayout.NODE_COUNT * 3;
    private static final float[] EMPTY_VERTICES = new float[0];
    private static final ThreadLocal<float[]> LEFT_BREAST_SCRATCH = ThreadLocal.withInitial(
            () -> new float[BREAST_VERTEX_VALUES]);
    private static final ThreadLocal<float[]> RIGHT_BREAST_SCRATCH = ThreadLocal.withInitial(
            () -> new float[BREAST_VERTEX_VALUES]);
    private static final Map<net.minecraft.resources.Identifier, Float> COLLIDER_DEPTH_SCALES = new ConcurrentHashMap<>();
    private BodyPhysicsTicker() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(BodyPhysicsTicker::onClientTick);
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
                if (SoftbodySolverTuning.flexiCollisionIntegration()) {
                    FlexiCollisionBridge.updateDeformableColliders(uuid, EMPTY_VERTICES, EMPTY_VERTICES);
                }
                continue;
            }
            IBodyConfig config = EntityBodyData.INSTANCE.get(uuid);
            LivingEntityLike adapter = new ClientLivingEntityAdapter(player);
            ClientBodyPhysics physics = ClientBodyPhysics.get(uuid);
            physics.tick(FIXED_DELTA_TIME, adapter, config, client.level);
            // Simulation is entirely owned by Anatomica. FlexiCollision only
            // consumes the optional collider snapshot produced from that state.
            if (!SoftbodySolverTuning.flexiCollisionIntegration()) continue;
            boolean breastCollisionEnabled = SoftbodySolverTuning.breastMeshCollisions()
                    && config.gender() == com.frank1o3.anatomica.config.Gender.FEMALE && config.breastsEnabled();
            float[] leftVertices = LEFT_BREAST_SCRATCH.get();
            float[] rightVertices = RIGHT_BREAST_SCRATCH.get();
            if (breastCollisionEnabled && physics.writeFlexiBreastMeshes(
                    config, leftVertices, rightVertices, colliderDepthScale(config))) {
                FlexiCollisionBridge.updateDeformableColliders(uuid, leftVertices, rightVertices);
            } else {
                FlexiCollisionBridge.updateDeformableColliders(uuid, EMPTY_VERTICES, EMPTY_VERTICES);
            }
        }
        ClientBodyPhysics.retainFor(activeEntityIds);
    }

    private static float colliderDepthScale(IBodyConfig config) {
        return COLLIDER_DEPTH_SCALES.computeIfAbsent(config.modelId(), id -> {
            ModelFactory factory = AnatomicaRegistries.INNER_MODELS.get(id).get().value();
            IDeformableModel model = factory.create();
            return model == null ? 1.0f : model.collisionDepthScale();
        });
    }
}
