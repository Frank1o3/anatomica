package com.frank1o3.anatomica.model;

import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.franklylib.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A mesh that can be skinned against an {@link IPhysicsEngine}'s current node
 * state.
 *
 * <p>
 * Every implementation — including the simplest built-in box shape — goes
 * through the
 * shared {@link NodeSkinning#skinAll} path in {@link #deform}. There is
 * intentionally
 * no per-model special-casing here: a model with few vertices just ends up
 * weighted
 * toward whichever handful of nodes are nearest.
 */
public interface IDeformableModel {

    /**
     * Rest-pose vertices, each pre-tagged with its physics node influences/weights.
     */
    ModelVertex[] baseVertices();

    /**
     * Flat triangle index list into {@link #baseVertices()}. Length must be a
     * multiple of 3.
     */
    int[] indices();

    /** Stable registry id for this model, e.g. {@code anatomica:box}. */
    Identifier id();

    /** Human-readable name shown in model-selection UI. */
    Component displayName();

    /** Model-specific neutral size multiplier; the standard block model is slightly reduced. */
    default float renderScale() { return 1.0f; }

    /** Depth ratio used to extend the matching FlexiCollision breast-mesh vertices. */
    default float collisionDepthScale() { return 1.0f; }

    /**
     * Returns this model's vertices deformed by the current state of
     * {@code engine},
     * in the same order as {@link #baseVertices()}.
     */
    default Vec3[] deform(IPhysicsEngine engine) {
        return NodeSkinning.skinAll(baseVertices(), engine);
    }

    /** Skins and applies Anatomica's depth-profiled size response in one pass. */
    default Vec3[] deform(IPhysicsEngine engine, float targetScale, float depth) {
        Vec3[] positions = deform(engine);
        ModelVertex[] vertices = baseVertices();
        float inverseDepth = depth == 0.0f ? 0.0f : 1.0f / depth;
        for (int i = 0; i < positions.length; i++) {
            Vec3 rest = vertices[i].restPosition();
            float ratio = depth == 0.0f ? 0.0f : Math.clamp(-rest.z() * inverseDepth, 0.0f, 1.0f);
            float profile = ratio * ratio * (3.0f - 2.0f * ratio);
            float localScale = 1.0f + (targetScale - 1.0f) * profile;
            Vec3 position = positions[i];
            positions[i] = new Vec3(
                    rest.x() * localScale + position.x() - rest.x(),
                    rest.y() * localScale + position.y() - rest.y(),
                    rest.z() * localScale + position.z() - rest.z());
        }
        return positions;
    }
}
