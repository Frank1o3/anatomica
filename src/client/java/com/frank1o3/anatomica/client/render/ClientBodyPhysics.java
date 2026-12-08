package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.anatomica.physics.LivingEntityLike;
import com.frank1o3.anatomica.physics.PhysicsEngineFactory;
import com.frank1o3.anatomica.physics.AnatomicaMovementColliders;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.client.physics.SoftbodyGridLayout;
import com.frank1o3.anatomica.client.physics.SoftbodySolverTuning;
import com.frank1o3.anatomica.client.physics.WorldBlockContactResolver;
import com.frank1o3.anatomica.physics.BodyAttachmentMath;
import com.frank1o3.franklylib.Vec3;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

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
    private static final float ARM_COLLISION_RADIUS = 0.125f;
    private static final float ARM_PENETRATION_RESPONSE = 0.35f;
    private static final float ARM_VELOCITY_RESPONSE = 0.20f;

    private static final Map<UUID, ClientBodyPhysics> HOLDERS = new ConcurrentHashMap<>();

    private final UUID entityId;
    private IPhysicsEngine leftEngine;
    private IPhysicsEngine rightEngine;
    private net.minecraft.resources.Identifier currentEngineId;
    private boolean currentIndependentSides;
    private boolean hasModelPose;
    private float lastTorsoXRot;
    private float lastTorsoYRot;
    private float lastTorsoZRot;
    private float lastTorsoX;
    private float lastTorsoY;
    private float lastTorsoZ;
    private float pendingTorsoXRot;
    private float pendingTorsoYRot;
    private float pendingTorsoZRot;
    private float pendingTorsoX;
    private float pendingTorsoY;
    private float pendingTorsoZ;
    private final float[] bodyPoseMatrix = new float[16];
    private double bodyPoseCameraX;
    private double bodyPoseCameraY;
    private double bodyPoseCameraZ;
    private double bodyPoseRenderX;
    private double bodyPoseRenderY;
    private double bodyPoseRenderZ;
    private float bodyPoseRenderYaw;
    private boolean hasWorldPose;
    private final float[] movementBodyBoxes = new float[AnatomicaMovementColliders.BODY_BOX_VALUES];
    private final boolean[] hasMovementBodyBox = new boolean[AnatomicaMovementColliders.BODY_BOX_COUNT];
    private volatile ArmCapsule leftArmPose;
    private volatile ArmCapsule rightArmPose;
    private ArmCapsule previousLeftArmPose;
    private ArmCapsule previousRightArmPose;
    private float[][] leftContactPositions = new float[3][SoftbodyGridLayout.NODE_COUNT];
    private float[][] rightContactPositions = new float[3][SoftbodyGridLayout.NODE_COUNT];

    private ClientBodyPhysics(UUID entityId) {
        this.entityId = entityId;
    }

    /** Gets or creates the holder for {@code entityUuid}. */
    public static ClientBodyPhysics get(UUID entityUuid) {
        return HOLDERS.computeIfAbsent(entityUuid, ClientBodyPhysics::new);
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
    public void tick(float deltaTime, LivingEntityLike entity, IBodyConfig config, Level level) {
        ensureEngines(config);
        applyTorsoMotion();
        if (config.physicsEnabled()) {
            float contactDelta = Float.isFinite(deltaTime) && deltaTime > 0.0f ? deltaTime : 1.0f / 20.0f;
            applyArmContacts(contactDelta, config);
        } else {
            // Do not turn pose movement made while physics was disabled into a
            // catch-up collision impulse when the setting is re-enabled.
            previousLeftArmPose = leftArmPose;
            previousRightArmPose = rightArmPose;
        }
        if (leftEngine != null) leftEngine.tick(deltaTime, entity, config);
        if (currentIndependentSides && rightEngine != null) rightEngine.tick(deltaTime, entity, config);
        if (config.physicsEnabled() && SoftbodySolverTuning.worldBlockContacts()) {
            resolveWorldContacts(level, config);
        }
        if (config.physicsEnabled() && currentIndependentSides && leftEngine != null && rightEngine != null) {
            resolveSideContacts(config);
        }
    }

    private void resolveWorldContacts(Level level, IBodyConfig config) {
        if (!hasWorldPose) return;
        if (leftEngine != null) {
            WorldBlockContactResolver.resolve(level, leftEngine, config, -1, bodyPoseMatrix,
                    bodyPoseCameraX, bodyPoseCameraY, bodyPoseCameraZ, false);
        }
        if (currentIndependentSides && rightEngine != null) {
            WorldBlockContactResolver.resolve(level, rightEngine, config, 1, bodyPoseMatrix,
                    bodyPoseCameraX, bodyPoseCameraY, bodyPoseCameraZ, false);
        } else if (leftEngine != null) {
            WorldBlockContactResolver.resolve(level, leftEngine, config, 1, bodyPoseMatrix,
                    bodyPoseCameraX, bodyPoseCameraY, bodyPoseCameraZ, true);
        }
    }

    /** Captures dynamic layer bounds in the player's yaw-local frame for local prediction and server sync. */
    public boolean writeMovementColliderBoxes(IBodyConfig config, float[] output) {
        if (output.length != AnatomicaMovementColliders.MOVEMENT_BOX_VALUES) return false;
        AnatomicaMovementColliders.writeDefaultBodyBoxes(output, 0);
        for (int i = 0; i < hasMovementBodyBox.length; i++) {
            if (hasMovementBodyBox[i]) {
                System.arraycopy(movementBodyBoxes, i * AnatomicaMovementColliders.BOX_COMPONENTS,
                        output, i * AnatomicaMovementColliders.BOX_COMPONENTS, AnatomicaMovementColliders.BOX_COMPONENTS);
            }
        }
        int breastOffset = AnatomicaMovementColliders.BODY_BOX_VALUES;
        if (config.gender() != com.frank1o3.anatomica.config.Gender.FEMALE || !config.breastsEnabled()) {
            AnatomicaMovementColliders.clearBreastBoxes(output, breastOffset);
            return true;
        }
        if (!hasWorldPose || leftEngine == null) {
            AnatomicaMovementColliders.writeDefaultBreastBoxes(output, breastOffset);
            return true;
        }
        IPhysicsEngine left = leftEngine;
        if (!WorldBlockContactResolver.writeLayerBounds(left, config, -1, false,
                bodyPoseMatrix, bodyPoseCameraX, bodyPoseCameraY, bodyPoseCameraZ,
                bodyPoseRenderX, bodyPoseRenderY, bodyPoseRenderZ, bodyPoseRenderYaw,
                output, breastOffset)) return false;
        IPhysicsEngine right = currentIndependentSides ? rightEngine : left;
        return WorldBlockContactResolver.writeLayerBounds(right, config, 1, !currentIndependentSides,
                bodyPoseMatrix, bodyPoseCameraX, bodyPoseCameraY, bodyPoseCameraZ,
                bodyPoseRenderX, bodyPoseRenderY, bodyPoseRenderZ, bodyPoseRenderYaw,
                output, breastOffset
                        + AnatomicaMovementColliders.BREAST_LAYERS_PER_SIDE * AnatomicaMovementColliders.BOX_COMPONENTS);
    }

    public void captureMovementBodyBox(int index, float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ) {
        if (index < 0 || index >= hasMovementBodyBox.length) return;
        int o = index * AnatomicaMovementColliders.BOX_COMPONENTS;
        movementBodyBoxes[o] = minX; movementBodyBoxes[o + 1] = minY; movementBodyBoxes[o + 2] = minZ;
        movementBodyBoxes[o + 3] = maxX; movementBodyBoxes[o + 4] = maxY; movementBodyBoxes[o + 5] = maxZ;
        hasMovementBodyBox[index] = true;
    }

    /** Stores the exact model-to-camera transform used by the body mesh renderer. */
    public synchronized void captureWorldPose(Matrix4f pose, double cameraX, double cameraY, double cameraZ,
            double renderX, double renderY, double renderZ, float renderYaw) {
        pose.get(bodyPoseMatrix);
        bodyPoseCameraX = cameraX;
        bodyPoseCameraY = cameraY;
        bodyPoseCameraZ = cameraZ;
        bodyPoseRenderX = renderX;
        bodyPoseRenderY = renderY;
        bodyPoseRenderZ = renderZ;
        bodyPoseRenderYaw = renderYaw;
        hasWorldPose = true;
    }

    /** Called from the rendered BODY model part after player and emote animations have posed it. */
    public synchronized void captureTorsoPose(float xRot, float yRot, float zRot, float x, float y, float z) {
        if (hasModelPose) {
            pendingTorsoXRot += wrapRadians(xRot - lastTorsoXRot);
            pendingTorsoYRot += wrapRadians(yRot - lastTorsoYRot);
            pendingTorsoZRot += wrapRadians(zRot - lastTorsoZRot);
            pendingTorsoX += (x - lastTorsoX) / 16.0f;
            pendingTorsoY += (y - lastTorsoY) / 16.0f;
            pendingTorsoZ += (z - lastTorsoZ) / 16.0f;
        } else {
            hasModelPose = true;
        }
        lastTorsoXRot = xRot;
        lastTorsoYRot = yRot;
        lastTorsoZRot = zRot;
        lastTorsoX = x;
        lastTorsoY = y;
        lastTorsoZ = z;
    }

    private synchronized void applyTorsoMotion() {
        if (!hasModelPose) return;
        if (pendingTorsoXRot == 0.0f && pendingTorsoYRot == 0.0f && pendingTorsoZRot == 0.0f
                && pendingTorsoX == 0.0f && pendingTorsoY == 0.0f && pendingTorsoZ == 0.0f) return;
        float leftSign = -1.0f;
        float rightSign = 1.0f;
        Vec3 leftImpulse = torsoImpulse(leftSign);
        Vec3 rightImpulse = torsoImpulse(rightSign);
        Vec3 localPoint = new Vec3(0.0f, 0.0f, -SoftbodyGridLayout.DEPTH * 0.65f);
        if (leftEngine != null) leftEngine.applyImpulse(localPoint, leftImpulse);
        if (currentIndependentSides && rightEngine != null) rightEngine.applyImpulse(localPoint, rightImpulse);
        pendingTorsoXRot = pendingTorsoYRot = pendingTorsoZRot = 0.0f;
        pendingTorsoX = pendingTorsoY = pendingTorsoZ = 0.0f;
    }

    private Vec3 torsoImpulse(float side) {
        float x = side * (clampPoseDelta(pendingTorsoZRot) * 0.08f
                + clampPoseDelta(pendingTorsoX) * 0.35f
                + clampPoseDelta(pendingTorsoYRot) * 0.04f);
        float y = clampPoseDelta(pendingTorsoY) * 0.35f;
        float z = clampPoseDelta(pendingTorsoXRot) * 0.08f
                + clampPoseDelta(pendingTorsoZ) * 0.35f;
        return new Vec3(x, y, z);
    }

    private static float clampPoseDelta(float delta) {
        return Math.clamp(delta, -0.5f, 0.5f);
    }

    private static float wrapRadians(float angle) {
        float wrapped = angle % ((float) Math.PI * 2.0f);
        if (wrapped > Math.PI) wrapped -= (float) Math.PI * 2.0f;
        if (wrapped < -Math.PI) wrapped += (float) Math.PI * 2.0f;
        return wrapped;
    }

    /**
     * Captures an animated player arm as a torso-local capsule. Vanilla exposes
     * one rigid twelve-pixel arm part, so its pivot and end point define the
     * proxy. The immutable snapshot is safely published from rendering to the
     * client physics tick.
     */
    public synchronized void captureArmPose(boolean left, float xRot, float yRot, float zRot,
            float x, float y, float z) {
        Vec3 pivot = modelPointToTorso(x / 16.0f, y / 16.0f, z / 16.0f);
        Vec3 armVector = rotateXYZ(0.0f, 0.75f, 0.0f, xRot, yRot, zRot);
        Vec3 endpoint = modelPointToTorso(x / 16.0f + armVector.x(),
                y / 16.0f + armVector.y(), z / 16.0f + armVector.z());
        ArmCapsule snapshot = new ArmCapsule(pivot.x(), pivot.y(), pivot.z(),
                endpoint.x(), endpoint.y(), endpoint.z());
        if (left) leftArmPose = snapshot;
        else rightArmPose = snapshot;
    }

    private Vec3 modelPointToTorso(float x, float y, float z) {
        Vec3 relative = rotateInverseXYZ(x - lastTorsoX / 16.0f,
                y - lastTorsoY / 16.0f, z - lastTorsoZ / 16.0f,
                lastTorsoXRot, lastTorsoYRot, lastTorsoZRot);
        return relative;
    }

    private void applyArmContacts(float deltaTime, IBodyConfig config) {
        ArmCapsule left = leftArmPose;
        ArmCapsule right = rightArmPose;
        if (left == null && right == null) return;
        if (left != null && leftEngine != null) {
            ArmCapsule old = previousLeftArmPose == null ? left : previousLeftArmPose;
            resolveArmCapsule(leftEngine, -1, left, old, config, false, deltaTime);
        }
        if (right != null) {
            IPhysicsEngine engine = currentIndependentSides ? rightEngine : leftEngine;
            if (engine != null) {
                ArmCapsule old = previousRightArmPose == null ? right : previousRightArmPose;
                resolveArmCapsule(engine, currentIndependentSides ? 1 : -1,
                        right, old, config, !currentIndependentSides, deltaTime);
            }
        }
        previousLeftArmPose = left;
        previousRightArmPose = right;
    }

    /** Resolves swept arm-capsule contacts against dynamic softbody nodes. */
    private static void resolveArmCapsule(IPhysicsEngine engine, int attachmentSide,
            ArmCapsule current, ArmCapsule previous, IBodyConfig config,
            boolean mirrorX, float deltaTime) {
        float dx0 = current.ax - previous.ax, dy0 = current.ay - previous.ay, dz0 = current.az - previous.az;
        float dx1 = current.bx - previous.bx, dy1 = current.by - previous.by, dz1 = current.bz - previous.bz;
        if (mirrorX) { dx0 = -dx0; dx1 = -dx1; }
        float maxTravel = Math.max(length(dx0, dy0, dz0), length(dx1, dy1, dz1));
        int sweepSteps = Math.clamp((int) Math.ceil(maxTravel / (ARM_COLLISION_RADIUS * 0.5f)), 1, 12);
        float radiusSquared = ARM_COLLISION_RADIUS * ARM_COLLISION_RADIUS;
        float angle = attachmentSide * Math.min(config.cleavage() * 100.0f, 10.0f)
                * (float) Math.PI / 180.0f;
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
        float requestedScale = 0.5f + config.size();
        float sideCenter = -attachmentSide * (BodyAttachmentMath.SIDE_X_OFFSET + config.spread());

        for (int node = 0; node < engine.nodeCount(); node++) {
            if (engine.isNodeFixed(node)) continue;
            Vec3 rest = engine.nodeRestPosition(node);
            float depth = Math.clamp(-rest.z() / SoftbodyGridLayout.DEPTH, 0.0f, 1.0f);
            float profile = depth * depth * (3.0f - 2.0f * depth);
            float localScale = 1.0f + (requestedScale - 1.0f) * profile;
            float localX = rest.x() * localScale + engine.nodePositionX(node) - rest.x();
            float localY = rest.y() + engine.nodePositionY(node) - rest.y();
            float localZ = rest.z() * localScale + engine.nodePositionZ(node) - rest.z();
            float nodeX = sideCenter + localX * cos + localZ * sin + config.offsetX();
            float nodeY = localY + BodyAttachmentMath.BASE_Y_OFFSET + config.offsetY();
            float nodeZ = -localX * sin + localZ * cos
                    + BodyAttachmentMath.BASE_Z_OFFSET - config.offsetZ();

            float bestDistanceSquared = Float.MAX_VALUE;
            float bestAlong = 0.0f;
            float bestX = 0.0f, bestY = 0.0f, bestZ = 0.0f;
            for (int step = 0; step <= sweepSteps; step++) {
                float alpha = (float) step / sweepSteps;
                float ax = lerp(previous.ax, current.ax, alpha);
                float ay = lerp(previous.ay, current.ay, alpha);
                float az = lerp(previous.az, current.az, alpha);
                float bx = lerp(previous.bx, current.bx, alpha);
                float by = lerp(previous.by, current.by, alpha);
                float bz = lerp(previous.bz, current.bz, alpha);
                if (mirrorX) { ax = -ax; bx = -bx; }
                float sx = bx - ax, sy = by - ay, sz = bz - az;
                float segmentLengthSquared = sx * sx + sy * sy + sz * sz;
                float along = segmentLengthSquared > 1.0e-8f
                        ? Math.clamp(((nodeX - ax) * sx + (nodeY - ay) * sy + (nodeZ - az) * sz)
                                / segmentLengthSquared, 0.0f, 1.0f)
                        : 0.0f;
                float cx = ax + sx * along, cy = ay + sy * along, cz = az + sz * along;
                float rx = nodeX - cx, ry = nodeY - cy, rz = nodeZ - cz;
                float distanceSquared = rx * rx + ry * ry + rz * rz;
                if (distanceSquared < bestDistanceSquared) {
                    bestDistanceSquared = distanceSquared;
                    bestAlong = along;
                    bestX = cx; bestY = cy; bestZ = cz;
                }
            }
            if (bestDistanceSquared >= radiusSquared) continue;

            float distance = (float) Math.sqrt(bestDistanceSquared);
            float nx, ny, nz;
            if (distance > 1.0e-6f) {
                nx = (nodeX - bestX) / distance;
                ny = (nodeY - bestY) / distance;
                nz = (nodeZ - bestZ) / distance;
            } else {
                nx = attachmentSide < 0 ? 1.0f : -1.0f;
                ny = nz = 0.0f;
            }

            // Approximate capsule-point velocity over the fixed tick; only its
            // component into the node contributes to the contact response.
            float armVx = lerp(dx0, dx1, bestAlong) / Math.max(deltaTime, 1.0e-4f);
            float armVy = lerp(dy0, dy1, bestAlong) / Math.max(deltaTime, 1.0e-4f);
            float armVz = lerp(dz0, dz1, bestAlong) / Math.max(deltaTime, 1.0e-4f);
            float inwardSpeed = Math.max(0.0f, armVx * nx + armVy * ny + armVz * nz);
            float magnitude = Math.min((ARM_COLLISION_RADIUS - distance) * ARM_PENETRATION_RESPONSE
                    + inwardSpeed * ARM_VELOCITY_RESPONSE, MAX_CONTACT_IMPULSE);

            // Convert shared attachment-space normal back to this engine's local frame.
            float localImpulseX = (nx * cos - nz * sin) * magnitude;
            float localImpulseZ = (nx * sin + nz * cos) * magnitude;
            if (mirrorX) localImpulseX = -localImpulseX;
            engine.applyNodeImpulse(node, localImpulseX, ny * magnitude, localImpulseZ);
        }
    }

    private static Vec3 rotateXYZ(float x, float y, float z, float xRot, float yRot, float zRot) {
        float cx = (float) Math.cos(xRot), sx = (float) Math.sin(xRot);
        float cy = (float) Math.cos(yRot), sy = (float) Math.sin(yRot);
        float cz = (float) Math.cos(zRot), sz = (float) Math.sin(zRot);
        float ry = y * cx - z * sx, rz = y * sx + z * cx;
        float rx2 = x * cy + rz * sy, rz2 = -x * sy + rz * cy;
        return new Vec3(rx2 * cz - ry * sz, rx2 * sz + ry * cz, rz2);
    }

    private static Vec3 rotateInverseXYZ(float x, float y, float z,
            float xRot, float yRot, float zRot) {
        float cz = (float) Math.cos(zRot), sz = (float) Math.sin(zRot);
        float cy = (float) Math.cos(yRot), sy = (float) Math.sin(yRot);
        float cx = (float) Math.cos(xRot), sx = (float) Math.sin(xRot);
        float rx = x * cz + y * sz, ry = -x * sz + y * cz;
        float rx2 = rx * cy - z * sy, rz2 = rx * sy + z * cy;
        return new Vec3(rx2, ry * cx + rz2 * sx, -ry * sx + rz2 * cx);
    }

    private static float lerp(float from, float to, float delta) { return from + (to - from) * delta; }
    private static float length(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }

    private record ArmCapsule(float ax, float ay, float az, float bx, float by, float bz) { }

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
        long entitySeed = entityId.getMostSignificantBits() ^ Long.rotateLeft(entityId.getLeastSignificantBits(), 23);
        if (rightEngine != null) {
            if (leftEngine != null) leftEngine.setInstanceSeed(entitySeed ^ 0x4C4546545F534944L);
            rightEngine.setInstanceSeed(entitySeed ^ 0x52494748545F5349L);
        }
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
