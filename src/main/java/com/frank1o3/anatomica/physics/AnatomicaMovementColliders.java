package com.frank1o3.anatomica.physics;

import com.frank1o3.franklylib.collision.EntityMovementCollider;
import com.frank1o3.franklylib.collision.EntityMovementColliders;
import com.frank1o3.anatomica.physics.PlayerHitboxScaleAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Builds Anatomica's movement boxes and keeps the live breast bounds for each player. */
public final class AnatomicaMovementColliders {
    public static final int BREAST_LAYERS_PER_SIDE = 5;
    public static final int BREAST_BOX_COUNT = BREAST_LAYERS_PER_SIDE * 2;
    public static final int BOX_COMPONENTS = 6;
    public static final int BODY_BOX_COUNT = 7;
    public static final int BODY_BOX_VALUES = BODY_BOX_COUNT * BOX_COMPONENTS;
    public static final int BREAST_BOX_VALUES = BREAST_BOX_COUNT * BOX_COMPONENTS;
    public static final int MOVEMENT_BOX_VALUES = BODY_BOX_VALUES + BREAST_BOX_VALUES;
    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static final float[][] BODY_BOXES = {
            {-0.20f, 0.0f, -0.14f, 0.20f, 1.80f, 0.14f}, // stable narrow core for ground support
            {-0.25f, 0.75f, -0.125f, 0.25f, 1.50f, 0.125f}, // torso
            {-0.25f, 1.50f, -0.25f, 0.25f, 1.80f, 0.25f}, // head
            {0.25f, 0.75f, -0.125f, 0.50f, 1.50f, 0.125f}, // left arm
            {-0.50f, 0.75f, -0.125f, -0.25f, 1.50f, 0.125f}, // right arm
            {0.0f, 0.0f, -0.125f, 0.125f, 0.80f, 0.125f}, // left leg
            {-0.125f, 0.0f, -0.125f, 0.0f, 0.80f, 0.125f} // right leg
    };

    private AnatomicaMovementColliders() { }

    public static void register(Entity entity, UUID uuid) {
        if (entity == null || uuid == null) return;
        State state = STATES.computeIfAbsent(uuid, ignored -> new State());
        EntityMovementColliders.register(entity, state);
    }

    public static void unregister(Entity entity, UUID uuid) {
        if (entity != null) EntityMovementColliders.unregister(entity);
        if (uuid != null) STATES.remove(uuid);
    }

    public static void updateBreastBoxes(UUID uuid, float[] boxes) {
        if (uuid == null || !validBreastBoxes(boxes)) return;
        State state = STATES.computeIfAbsent(uuid, ignored -> new State());
        state.breastBoxes = boxes.clone();
        state.hasBreastBoxes = true;
    }

    public static void updateMovementBoxes(UUID uuid, float[] boxes) {
        if (uuid == null || !validMovementBoxes(boxes)) return;
        State state = STATES.computeIfAbsent(uuid, ignored -> new State());
        state.bodyBoxes = java.util.Arrays.copyOfRange(boxes, 0, BODY_BOX_VALUES);
        if (hasNonZeroBreastBoxes(boxes, BODY_BOX_VALUES)) {
            state.breastBoxes = java.util.Arrays.copyOfRange(boxes, BODY_BOX_VALUES, MOVEMENT_BOX_VALUES);
            state.hasBreastBoxes = true;
        } else {
            state.breastBoxes = null;
            state.hasBreastBoxes = false;
        }
        state.hasBodyBoxes = true;
    }

    public static void writeDefaultBodyBoxes(float[] output, int offset) {
        for (int i = 0; i < BODY_BOX_COUNT; i++) {
            System.arraycopy(BODY_BOXES[i], 0, output, offset + i * BOX_COMPONENTS, BOX_COMPONENTS);
        }
    }

    public static void writeDefaultBreastBoxes(float[] output, int offset) {
        System.arraycopy(DEFAULT_BREAST_BOXES, 0, output, offset, BREAST_BOX_VALUES);
    }

    public static void clearBreastBoxes(float[] output, int offset) {
        java.util.Arrays.fill(output, offset, offset + BREAST_BOX_VALUES, 0.0f);
    }

    public static float[] copyBreastBoxes(UUID uuid) {
        State state = STATES.get(uuid);
        if (state == null || !state.hasBreastBoxes) return null;
        return state.breastBoxes.clone();
    }

    public static boolean validBreastBoxes(float[] boxes) {
        return boxes != null && boxes.length == BREAST_BOX_VALUES && validBreastBoxesAt(boxes, 0);
    }

    private static boolean validBreastBoxesAt(float[] boxes, int start) {
        if (!hasNonZeroBreastBoxes(boxes, start)) return true;
        for (int box = 0; box < BREAST_BOX_COUNT; box++) {
            int o = start + box * BOX_COMPONENTS;
            float minX = boxes[o], minY = boxes[o + 1], minZ = boxes[o + 2];
            float maxX = boxes[o + 3], maxY = boxes[o + 4], maxZ = boxes[o + 5];
            if (!Float.isFinite(minX) || !Float.isFinite(minY) || !Float.isFinite(minZ)
                    || !Float.isFinite(maxX) || !Float.isFinite(maxY) || !Float.isFinite(maxZ)) return false;
            // The body-part pose can rotate during walking, swimming, and emotes,
            // so validate against the same broad local range as the body boxes.
            if (minX < -1.0f || minY < -0.4f || minZ < -1.0f
                    || maxX > 1.0f || maxY > 2.2f || maxZ > 1.0f) return false;
            if (maxX <= minX || maxY <= minY || maxZ <= minZ
                    || maxX - minX > 0.9f || maxY - minY > 0.9f || maxZ - minZ > 0.9f) return false;
        }
        return true;
    }

    private static boolean hasNonZeroBreastBoxes(float[] boxes, int start) {
        for (int i = start; i < start + BREAST_BOX_VALUES; i++) {
            if (boxes[i] != 0.0f) return true;
        }
        return false;
    }

    public static boolean validMovementBoxes(float[] boxes) {
        if (boxes == null || boxes.length != MOVEMENT_BOX_VALUES) return false;
        for (int box = 0; box < BODY_BOX_COUNT; box++) {
            int o = box * BOX_COMPONENTS;
            float minX = boxes[o], minY = boxes[o + 1], minZ = boxes[o + 2];
            float maxX = boxes[o + 3], maxY = boxes[o + 4], maxZ = boxes[o + 5];
            if (!Float.isFinite(minX) || !Float.isFinite(minY) || !Float.isFinite(minZ)
                    || !Float.isFinite(maxX) || !Float.isFinite(maxY) || !Float.isFinite(maxZ)) return false;
            if (minX < -1.0f || minY < -0.4f || minZ < -1.0f
                    || maxX > 1.0f || maxY > 2.2f || maxZ > 1.0f) return false;
            if (maxX - minX < 0.02f || maxY - minY < 0.02f || maxZ - minZ < 0.02f
                    || maxX - minX > 1.25f || maxY - minY > 1.25f || maxZ - minZ > 1.25f) return false;
        }
        return validBreastBoxesAt(boxes, BODY_BOX_VALUES);
    }

    private static final class State implements EntityMovementCollider {
        private volatile float[] bodyBoxes;
        private volatile float[] breastBoxes;
        private volatile boolean hasBodyBoxes;
        private volatile boolean hasBreastBoxes;
        @Override
        public void forEachCollisionBox(Entity entity, Consumer<AABB> output) {
            var position = entity.position();
            float bodyYaw = entity instanceof LivingEntity living ? living.yBodyRot : entity.getYRot();
            float yaw = -bodyYaw * ((float) Math.PI / 180.0f);
            float cos = (float) Math.cos(yaw), sin = (float) Math.sin(yaw);
            float[] body = hasBodyBoxes ? bodyBoxes : null;
            for (int i = 0; i < BODY_BOX_COUNT; i++) {
                int o = i * BOX_COMPONENTS;
                float[] part = body == null ? BODY_BOXES[i] : body;
                int p = body == null ? 0 : o;
                emitRotatedBox(position.x, position.y, position.z, cos, sin,
                        part[p], part[p + 1], part[p + 2], part[p + 3], part[p + 4], part[p + 5], output);
            }
            float[] breasts = hasBreastBoxes ? breastBoxes : null;
            if (breasts == null) return;
            for (int i = 0; i < BREAST_BOX_COUNT; i++) {
                int o = i * BOX_COMPONENTS;
                emitRotatedBox(position.x, position.y, position.z, cos, sin,
                        breasts[o], breasts[o + 1], breasts[o + 2],
                        breasts[o + 3], breasts[o + 4], breasts[o + 5], output);
            }
        }

        private static void emitRotatedBox(double px, double py, double pz, float cos, float sin,
                float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                Consumer<AABB> output) {
            double worldMinX = Double.POSITIVE_INFINITY, worldMaxX = Double.NEGATIVE_INFINITY;
            double worldMinZ = Double.POSITIVE_INFINITY, worldMaxZ = Double.NEGATIVE_INFINITY;
            for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
                float lx = x == 0 ? minX : maxX;
                float lz = z == 0 ? minZ : maxZ;
                double wx = lx * cos + lz * sin;
                double wz = -lx * sin + lz * cos;
                worldMinX = Math.min(worldMinX, wx); worldMaxX = Math.max(worldMaxX, wx);
                worldMinZ = Math.min(worldMinZ, wz); worldMaxZ = Math.max(worldMaxZ, wz);
            }
            output.accept(new AABB(px + worldMinX, py + minY, pz + worldMinZ,
                    px + worldMaxX, py + maxY, pz + worldMaxZ));
        }
    }

    private static final float[] DEFAULT_BREAST_BOXES = createDefaultBreastBoxes();

    private static float[] createDefaultBreastBoxes() {
        float[] boxes = new float[BREAST_BOX_VALUES];
        for (int side = 0; side < 2; side++) {
            float centerX = side == 0 ? 0.126f : -0.126f;
            for (int layer = 0; layer < BREAST_LAYERS_PER_SIDE; layer++) {
                int i = (side * BREAST_LAYERS_PER_SIDE + layer) * BOX_COMPONENTS;
                float back = -0.15f - layer * 0.035f;
                boxes[i] = centerX - 0.08f; boxes[i + 1] = 0.91f; boxes[i + 2] = back - 0.02f;
                boxes[i + 3] = centerX + 0.08f; boxes[i + 4] = 1.28f; boxes[i + 5] = back + 0.055f;
            }
        }
        return boxes;
    }
}
