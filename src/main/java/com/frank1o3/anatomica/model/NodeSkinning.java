package com.frank1o3.anatomica.model;

import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.franklylib.Vec3;

/**
 * Blends a single {@link ModelVertex}'s rest position against the current state
 * of a
 * driving {@link IPhysicsEngine}, using the vertex's precomputed node influence
 * weights.
 *
 * <p>
 * This is the one and only vertex-skinning code path in Anatomica: every
 * {@link IDeformableModel}, including the simplest box model, is skinned
 * through this
 * exact method. There is no separate "legacy" or "static" fallback path — a
 * model with
 * no meaningful physics coupling simply has all its vertices weighted toward
 * whichever
 * node(s) are nearest, degenerating naturally rather than needing special-case
 * code.
 *
 * <p>
 * Deliberately common-side: this is plain vector math over
 * {@link IPhysicsEngine},
 * with no rendering or client dependency, so it can be unit tested without a
 * running
 * client.
 */
public final class NodeSkinning {

    private NodeSkinning() {
    }

    public static Vec3 skin(ModelVertex vertex, IPhysicsEngine engine) {
        if (engine == null) {
            return vertex.restPosition();
        }
        int[] influences = vertex.nodeInfluences();
        float[] weights = vertex.nodeWeights();

        Vec3 accumulatedDelta = Vec3.ZERO;
        float totalWeight = 0f;

        for (int k = 0; k < influences.length; k++) {
            int node = influences[k];
            float weight = weights[k];
            if (weight <= 0f) {
                continue;
            }
            Vec3 delta = engine.interpolatedNodePosition(node).subtract(engine.nodeRestPosition(node));
            accumulatedDelta = accumulatedDelta.add(delta.scale(weight));
            totalWeight += weight;
        }

        if (totalWeight <= 0f) {
            return vertex.restPosition();
        }
        return vertex.restPosition().add(accumulatedDelta.scale(1f / totalWeight));
    }

    /** Skins every vertex of {@code vertices} against {@code engine}, in order. */
    public static Vec3[] skinAll(ModelVertex[] vertices, IPhysicsEngine engine) {
        return skinAll(vertices, engine, 1.0f, Vec3.ZERO);
    }

    /** Skins and uniformly resizes each point around {@code pivot}. */
    public static Vec3[] skinAll(ModelVertex[] vertices, IPhysicsEngine engine,
            float targetScale, Vec3 pivot) {
        if (engine == null) {
            Vec3[] out = new Vec3[vertices.length];
            for (int i = 0; i < vertices.length; i++) {
                Vec3 rest = vertices[i].restPosition();
                out[i] = new Vec3(
                        pivot.x() + (rest.x() - pivot.x()) * targetScale,
                        pivot.y() + (rest.y() - pivot.y()) * targetScale,
                        pivot.z() + (rest.z() - pivot.z()) * targetScale);
            }
            return out;
        }

        int count = engine.nodeCount();
        float[] nodeDeltaX = new float[count];
        float[] nodeDeltaY = new float[count];
        float[] nodeDeltaZ = new float[count];
        for (int i = 0; i < count; i++) {
            Vec3 rest = engine.nodeRestPosition(i);
            nodeDeltaX[i] = engine.interpolatedNodeX(i) - rest.x();
            nodeDeltaY[i] = engine.interpolatedNodeY(i) - rest.y();
            nodeDeltaZ[i] = engine.interpolatedNodeZ(i) - rest.z();
        }

        Vec3[] out = new Vec3[vertices.length];
        for (int i = 0; i < vertices.length; i++) {
            ModelVertex vertex = vertices[i];
            int[] influences = vertex.nodeInfluences();
            float[] weights = vertex.nodeWeights();

            float totalDeltaX = 0f;
            float totalDeltaY = 0f;
            float totalDeltaZ = 0f;
            float totalWeight = 0f;
            Vec3 rest = vertex.restPosition();

            for (int k = 0; k < influences.length; k++) {
                int node = influences[k];
                float weight = weights[k];
                if (weight <= 0f || node < 0 || node >= count) {
                    continue;
                }
                totalDeltaX += nodeDeltaX[node] * weight;
                totalDeltaY += nodeDeltaY[node] * weight;
                totalDeltaZ += nodeDeltaZ[node] * weight;
                totalWeight += weight;
            }

            if (totalWeight <= 0f) {
                out[i] = new Vec3(
                        pivot.x() + (rest.x() - pivot.x()) * targetScale,
                        pivot.y() + (rest.y() - pivot.y()) * targetScale,
                        pivot.z() + (rest.z() - pivot.z()) * targetScale);
            } else {
                float invWeight = 1f / totalWeight;
                out[i] = new Vec3(
                        pivot.x() + (rest.x() + totalDeltaX * invWeight - pivot.x()) * targetScale,
                        pivot.y() + (rest.y() + totalDeltaY * invWeight - pivot.y()) * targetScale,
                        pivot.z() + (rest.z() + totalDeltaZ * invWeight - pivot.z()) * targetScale);
            }
        }
        return out;
    }

    /** Retains the original overload while applying the size uniformly. */
    public static Vec3[] skinAll(ModelVertex[] vertices, IPhysicsEngine engine,
            float targetScale, float ignoredDepth) {
        return skinAll(vertices, engine, targetScale, Vec3.ZERO);
    }
}
