package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.anatomica.physics.LivingEntityLike;
import com.frank1o3.anatomica.physics.PhysicsEngineFactory;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.client.physics.SoftbodyGridLayout;
import com.frank1o3.anatomica.physics.BodyAttachmentMath;
import com.frank1o3.franklylib.Vec3;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the left and right body physics engines for one tracked entity.
 */
public final class ClientBodyPhysics {

    private static final float CONTACT_RADIUS = 0.0005f;
    private static final float CONTACT_STIFFNESS = 8.0f;
    private static final float MAX_CONTACT_IMPULSE = 0.02f;

    private static final Map<UUID, ClientBodyPhysics> HOLDERS = new ConcurrentHashMap<>();

    private IPhysicsEngine leftEngine;
    private IPhysicsEngine rightEngine;
    private net.minecraft.resources.Identifier currentEngineId;
    private boolean currentIndependentSides;
    private float[][] leftContactPositions = new float[3][SoftbodyGridLayout.NODE_COUNT];
    private float[][] rightContactPositions = new float[3][SoftbodyGridLayout.NODE_COUNT];

    private ClientBodyPhysics() {
    }

    /** Gets or creates the holder for {@code entityUuid}. */
    public static ClientBodyPhysics get(UUID entityUuid) {
        return HOLDERS.computeIfAbsent(entityUuid, id -> new ClientBodyPhysics());
    }

    public static void remove(UUID entityUuid) {
        ClientBodyPhysics removed = HOLDERS.remove(entityUuid);
        if (removed != null) removed.closeEngines();
    }

    public static void clearAll() {
        HOLDERS.values().forEach(ClientBodyPhysics::closeEngines);
        HOLDERS.clear();
    }

    /** Drops simulation state for entities no longer present in the client world. */
    public static void retainFor(Set<UUID> activeEntityIds) {
        HOLDERS.entrySet().removeIf(entry -> {
            if (activeEntityIds.contains(entry.getKey())) return false;
            entry.getValue().closeEngines();
            return true;
        });
    }

    /**
     * Advances the owned engine(s) by one tick.
     * Call once per client entity tick.
     */
    public void tick(float deltaTime, LivingEntityLike entity, IBodyConfig config) {
        ensureEngines(config);
        if (leftEngine != null) leftEngine.tick(deltaTime, entity, config);
        if (currentIndependentSides && rightEngine != null) rightEngine.tick(deltaTime, entity, config);
        if (config.physicsEnabled() && currentIndependentSides && leftEngine != null && rightEngine != null) {
            resolveSideContacts(config);
        }
    }

    /** Applies low-cost node-to-node contacts between the two independent meshes. */
    private void resolveSideContacts(IBodyConfig config) {
        ensureContactCapacity(leftEngine.nodeCount(), rightEngine.nodeCount());
        fillContactPositions(leftEngine, -1, config, leftContactPositions);
        fillContactPositions(rightEngine, 1, config, rightContactPositions);

        float diameter = CONTACT_RADIUS * 2.0f;
        float diameterSquared = diameter * diameter;
        float outwardAngle = Math.min(config.cleavage() * 100.0f, 10.0f) * (float) Math.PI / 180.0f;
        float leftCos = (float) Math.cos(-outwardAngle);
        float leftSin = (float) Math.sin(-outwardAngle);
        float rightCos = (float) Math.cos(outwardAngle);
        float rightSin = (float) Math.sin(outwardAngle);

        for (int left = 0; left < leftEngine.nodeCount(); left++) {
            if (leftEngine.isNodeFixed(left)) continue;
            for (int right = 0; right < rightEngine.nodeCount(); right++) {
                if (rightEngine.isNodeFixed(right)) continue;

                float dx = rightContactPositions[0][right] - leftContactPositions[0][left];
                float dy = rightContactPositions[1][right] - leftContactPositions[1][left];
                float dz = rightContactPositions[2][right] - leftContactPositions[2][left];
                float distanceSquared = dx * dx + dy * dy + dz * dz;
                if (distanceSquared >= diameterSquared) continue;

                float distance = (float) Math.sqrt(distanceSquared);
                float nx, ny, nz;
                if (distance > 1.0e-6f) {
                    nx = dx / distance;
                    ny = dy / distance;
                    nz = dz / distance;
                } else {
                    nx = -1.0f;
                    ny = nz = 0.0f;
                }

                float impulseMagnitude = Math.min((diameter - distance) * CONTACT_STIFFNESS,
                        MAX_CONTACT_IMPULSE);
                // Convert the shared attachment-space response back into each engine's local frame.
                Vec3 leftImpulse = new Vec3(
                        -(nx * leftCos - nz * leftSin) * impulseMagnitude,
                        -ny * impulseMagnitude,
                        -(nx * leftSin + nz * leftCos) * impulseMagnitude);
                Vec3 rightImpulse = new Vec3(
                        (nx * rightCos - nz * rightSin) * impulseMagnitude,
                        ny * impulseMagnitude,
                        (nx * rightSin + nz * rightCos) * impulseMagnitude);
                leftEngine.applyNodeImpulse(left, leftImpulse);
                rightEngine.applyNodeImpulse(right, rightImpulse);
            }
        }
    }

    private void ensureContactCapacity(int leftCount, int rightCount) {
        if (leftContactPositions[0].length != leftCount) leftContactPositions = new float[3][leftCount];
        if (rightContactPositions[0].length != rightCount) rightContactPositions = new float[3][rightCount];
    }

    private static void fillContactPositions(IPhysicsEngine engine, int side, IBodyConfig config, float[][] output) {
        float requestedScale = 0.5f + config.size();
        float sideCenter = -side * (BodyAttachmentMath.SIDE_X_OFFSET + config.spread());
        float angle = side * Math.min(config.cleavage() * 100.0f, 10.0f) * (float) Math.PI / 180.0f;
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        for (int i = 0; i < engine.nodeCount(); i++) {
            Vec3 rest = engine.nodeRestPosition(i);
            Vec3 current = engine.nodePosition(i);
            float depth = Math.clamp(-rest.z() / SoftbodyGridLayout.DEPTH, 0.0f, 1.0f);
            float profile = depth * depth * (3.0f - 2.0f * depth);
            float localScale = 1.0f + (requestedScale - 1.0f) * profile;
            float x = rest.x() * localScale + current.x() - rest.x();
            float y = rest.y() * localScale + current.y() - rest.y();
            float z = rest.z() * localScale + current.z() - rest.z();
            output[0][i] = sideCenter + x * cos + z * sin;
            output[1][i] = y;
            output[2][i] = -x * sin + z * cos;
        }
    }

    /**
     * The left-side engine. Call {@link #ensureEngines(IBodyConfig)} first if needed.
     */
    public IPhysicsEngine leftEngine() {
        return leftEngine;
    }

    /**
     * The right-side engine: the independent right engine if
     * {@link IBodyConfig#independentSides()}, otherwise the same left engine (the
     * renderer mirrors it via an X-flip instead of simulating a second copy).
     */
    public IPhysicsEngine rightEngine() {
        return currentIndependentSides ? rightEngine : leftEngine;
    }

    /**
     * Ensures engine instances exist and match the given {@code config}. Safe to
     * call before rendering or ticking.
     */
    public void ensureEngines(IBodyConfig config) {
        boolean engineChanged = leftEngine == null || !config.physicsEngineId().equals(currentEngineId);
        boolean sidesChanged = config.independentSides() != currentIndependentSides;

        if (!engineChanged && !sidesChanged) {
            return;
        }

        closeEngines();
        PhysicsEngineFactory factory = AnatomicaRegistries.PHYSICS_ENGINES.getValue(config.physicsEngineId());
        leftEngine = factory != null ? factory.create() : null;
        rightEngine = config.independentSides() && factory != null ? factory.create() : null;
        currentEngineId = config.physicsEngineId();
        currentIndependentSides = config.independentSides();
    }

    private void closeEngines() {
        closeEngine(leftEngine);
        closeEngine(rightEngine);
        leftEngine = null;
        rightEngine = null;
    }

    private static void closeEngine(IPhysicsEngine engine) {
        if (engine instanceof AutoCloseable closeable) {
            try { closeable.close(); } catch (Exception ignored) { }
        }
    }
}
