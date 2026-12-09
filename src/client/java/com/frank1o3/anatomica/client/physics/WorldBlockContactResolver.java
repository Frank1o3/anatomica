package com.frank1o3.anatomica.client.physics;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.physics.BodyAttachmentMath;
import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.anatomica.physics.AnatomicaColliderLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Resolves the soft-body nodes against only the block cells each node touches. */
public final class WorldBlockContactResolver {
    private static final float NODE_RADIUS = 0.022f;
    private static final float MAX_CORRECTION = 0.05f;
    private static final ThreadLocal<float[][]> POINT_SCRATCH = ThreadLocal.withInitial(() -> new float[][] { new float[3], new float[3] });

    private WorldBlockContactResolver() { }

    public static void resolve(Level level, IPhysicsEngine engine, IBodyConfig config, int side,
            float[] bodyPoseMatrix, double cameraX, double cameraY, double cameraZ, boolean mirrorX) {
        if (level == null || engine == null || !engine.supportsWorldContacts()) return;
        float m00 = bodyPoseMatrix[0], m10 = bodyPoseMatrix[4], m20 = bodyPoseMatrix[8];
        float m01 = bodyPoseMatrix[1], m11 = bodyPoseMatrix[5], m21 = bodyPoseMatrix[9];
        float m02 = bodyPoseMatrix[2], m12 = bodyPoseMatrix[6], m22 = bodyPoseMatrix[10];
        float tx = bodyPoseMatrix[12] + (float) cameraX;
        float ty = bodyPoseMatrix[13] + (float) cameraY;
        float tz = bodyPoseMatrix[14] + (float) cameraZ;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        float[][] scratch = POINT_SCRATCH.get();
        float[] attached = scratch[0];
        float[] point = scratch[1];
        float requestedScale = 0.5f + config.size();

        for (int node = 0; node < engine.nodeCount(); node++) {
            if (engine.isNodeFixed(node)) continue;
            float restX = engine.nodeRestPositionX(node);
            float restY = engine.nodeRestPositionY(node);
            float restZ = engine.nodeRestPositionZ(node);
            float depth = Math.clamp(-restZ / SoftbodyGridLayout.DEPTH, 0.0f, 1.0f);
            float depthProfile = depth * depth * (3.0f - 2.0f * depth);
            float nodeScale = 1.0f + (requestedScale - 1.0f) * depthProfile;
            float localX = restX * nodeScale + engine.nodePositionX(node) - restX;
            if (mirrorX) localX = -localX;
            float localY = restY * nodeScale + engine.nodePositionY(node) - restY;
            float localZ = restZ * nodeScale + engine.nodePositionZ(node) - restZ;
            BodyAttachmentMath.transformBreastPoint(config, side, localX, localY, localZ, 0.0f, attached, 0);
            float worldX = tx + m00 * attached[0] + m10 * attached[1] + m20 * attached[2];
            float worldY = ty + m01 * attached[0] + m11 * attached[1] + m21 * attached[2];
            float worldZ = tz + m02 * attached[0] + m12 * attached[1] + m22 * attached[2];

            int minX = floor(worldX - NODE_RADIUS), maxX = floor(worldX + NODE_RADIUS);
            int minY = floor(worldY - NODE_RADIUS), maxY = floor(worldY + NODE_RADIUS);
            int minZ = floor(worldZ - NODE_RADIUS), maxZ = floor(worldZ + NODE_RADIUS);
            for (int bx = minX; bx <= maxX; bx++) for (int by = minY; by <= maxY; by++) for (int bz = minZ; bz <= maxZ; bz++) {
                mutable.set(bx, by, bz);
                if (!level.hasChunkAt(mutable)) continue;
                VoxelShape shape = level.getBlockState(mutable).getCollisionShape(level, mutable);
                if (shape.isEmpty()) continue;
                for (AABB localBox : shape.toAabbs()) {
                    float loX = bx + (float) localBox.minX, loY = by + (float) localBox.minY, loZ = bz + (float) localBox.minZ;
                    float hiX = bx + (float) localBox.maxX, hiY = by + (float) localBox.maxY, hiZ = bz + (float) localBox.maxZ;
                    float qx = clamp(worldX, loX, hiX), qy = clamp(worldY, loY, hiY), qz = clamp(worldZ, loZ, hiZ);
                    float dx = worldX - qx, dy = worldY - qy, dz = worldZ - qz;
                    float distanceSquared = dx * dx + dy * dy + dz * dz;
                    float nx, ny, nz, penetration;
                    if (distanceSquared > 1.0e-10f) {
                        float distance = (float) Math.sqrt(distanceSquared);
                        penetration = NODE_RADIUS - distance;
                        if (penetration <= 0.0f) continue;
                        nx = dx / distance; ny = dy / distance; nz = dz / distance;
                    } else {
                        float left = worldX - loX, right = hiX - worldX;
                        float down = worldY - loY, up = hiY - worldY;
                        float back = worldZ - loZ, front = hiZ - worldZ;
                        float nearest = Math.min(Math.min(Math.min(left, right), Math.min(down, up)), Math.min(back, front));
                        if (nearest == left) { nx = -1; ny = nz = 0; }
                        else if (nearest == right) { nx = 1; ny = nz = 0; }
                        else if (nearest == down) { ny = -1; nx = nz = 0; }
                        else if (nearest == up) { ny = 1; nx = nz = 0; }
                        else if (nearest == back) { nz = -1; nx = ny = 0; }
                        else { nz = 1; nx = ny = 0; }
                        penetration = NODE_RADIUS + nearest;
                    }
                    float amount = Math.min(MAX_CORRECTION, penetration);
                    float wx = nx * amount, wy = ny * amount, wz = nz * amount;
                    if (!inverseTransformVector(bodyPoseMatrix, wx, wy, wz, point)) continue;
                    float yPixels = (BodyAttachmentMath.BASE_Y_OFFSET + config.offsetY() + localY) * 16.0f;
                    float widthRatio = BodyAttachmentMath.torsoWidthRatio(yPixels, config);
                    float angle = side * Math.min(config.cleavage() * 100.0f, 10.0f) * ((float) Math.PI / 180.0f);
                    float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
                    float scaledDx = point[0] / widthRatio;
                    float nodeDx = scaledDx * cos - point[2] * sin;
                    float nodeDz = scaledDx * sin + point[2] * cos;
                    if (mirrorX) nodeDx = -nodeDx;
                    float invLength = 1.0f / (float) Math.sqrt(nodeDx * nodeDx + point[1] * point[1] + nodeDz * nodeDz);
                    float normalX = nodeDx * invLength, normalY = point[1] * invLength, normalZ = nodeDz * invLength;
                    engine.correctNodeContact(node, nodeDx, point[1], nodeDz, normalX, normalY, normalZ);
                    worldX += wx; worldY += wy; worldZ += wz;
                }
            }
        }
    }

    /** Writes live layer bounds for one breast; this legacy approximation is not a mesh collider. */
    public static boolean writeLayerBounds(IPhysicsEngine engine, IBodyConfig config,
            int side, boolean mirrorX, float depthScale, float[] poseMatrix, double cameraX, double cameraY, double cameraZ,
            double renderX, double renderY, double renderZ, float renderBodyYaw,
            float[] output, int outputOffset) {
        if (engine == null || poseMatrix == null || poseMatrix.length < 16) return false;
        float m00 = poseMatrix[0], m10 = poseMatrix[4], m20 = poseMatrix[8];
        float m01 = poseMatrix[1], m11 = poseMatrix[5], m21 = poseMatrix[9];
        float m02 = poseMatrix[2], m12 = poseMatrix[6], m22 = poseMatrix[10];
        float tx = poseMatrix[12] + (float) cameraX;
        float ty = poseMatrix[13] + (float) cameraY;
        float tz = poseMatrix[14] + (float) cameraZ;
        float yaw = -renderBodyYaw * ((float) Math.PI / 180.0f);
        float yawCos = (float) Math.cos(yaw), yawSin = (float) Math.sin(yaw);
        float requestedScale = 0.5f + config.size();
        float[] attached = POINT_SCRATCH.get()[0];
        for (int layer = 0; layer < SoftbodyGridLayout.LAYERS; layer++) {
            float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
            for (int row = 0; row < SoftbodyGridLayout.ROWS; row++) {
                for (int col = 0; col < SoftbodyGridLayout.COLS; col++) {
                    int node = SoftbodyGridLayout.index(col, row, layer);
                    float restX = engine.nodeRestPositionX(node), restY = engine.nodeRestPositionY(node);
                    float restZ = engine.nodeRestPositionZ(node);
                    float depth = Math.clamp(-restZ / SoftbodyGridLayout.DEPTH, 0.0f, 1.0f);
                    float profile = depth * depth * (3.0f - 2.0f * depth);
                    float nodeScale = 1.0f + (requestedScale - 1.0f) * profile;
                    float localX = restX * nodeScale + engine.nodePositionX(node) - restX;
                    if (mirrorX) localX = -localX;
                    float localY = restY * nodeScale + engine.nodePositionY(node) - restY;
                    float localZ = restZ * nodeScale + engine.nodePositionZ(node) - restZ;
                    BodyAttachmentMath.transformBreastPoint(config, side, localX, localY, localZ, 0.0f, attached, 0);
                    float worldX = tx + m00 * attached[0] + m10 * attached[1] + m20 * attached[2];
                    float worldY = ty + m01 * attached[0] + m11 * attached[1] + m21 * attached[2];
                    float worldZ = tz + m02 * attached[0] + m12 * attached[1] + m22 * attached[2];
                    float dx = worldX - (float) renderX, dz = worldZ - (float) renderZ;
                    float entityX = dx * yawCos - dz * yawSin;
                    float entityZ = dx * yawSin + dz * yawCos;
                    // Keep the rendered, world-facing coordinates in the entity-yaw-local frame.
                    // FlexiCollision reapplies entity yaw, but not the renderer's 180-degree model turn.
                    float entityY = worldY - (float) renderY;
                    minX = Math.min(minX, entityX); maxX = Math.max(maxX, entityX);
                    minY = Math.min(minY, entityY); maxY = Math.max(maxY, entityY);
                    minZ = Math.min(minZ, entityZ); maxZ = Math.max(maxZ, entityZ);
                }
            }
            int o = outputOffset + layer * AnatomicaColliderLayout.BOX_COMPONENTS;
            float modelDepthExtension = Math.max(0.0f, depthScale - 1.0f) * SoftbodyGridLayout.DEPTH
                    * (requestedScale * layer / (SoftbodyGridLayout.LAYERS - 1.0f));
            output[o] = minX - 0.02f; output[o + 1] = minY - 0.02f;
            output[o + 2] = minZ + modelDepthExtension - 0.02f;
            output[o + 3] = maxX + 0.02f; output[o + 4] = maxY + 0.02f;
            output[o + 5] = maxZ + modelDepthExtension + 0.02f;
        }
        return true;
    }

    private static int floor(float value) { return (int) Math.floor(value); }
    private static float clamp(float v, float min, float max) { return Math.max(min, Math.min(max, v)); }

    private static boolean inverseTransformVector(float[] matrix, float x, float y, float z, float[] out) {
        float a = matrix[0], b = matrix[4], c = matrix[8];
        float d = matrix[1], e = matrix[5], f = matrix[9];
        float g = matrix[2], h = matrix[6], i = matrix[10];
        float determinant = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        if (Math.abs(determinant) < 1.0e-8f) return false;
        float inverse = 1.0f / determinant;
        out[0] = ((e * i - f * h) * x + (c * h - b * i) * y + (b * f - c * e) * z) * inverse;
        out[1] = ((f * g - d * i) * x + (a * i - c * g) * y + (c * d - a * f) * z) * inverse;
        out[2] = ((d * h - e * g) * x + (b * g - a * h) * y + (a * e - b * d) * z) * inverse;
        return true;
    }
}
