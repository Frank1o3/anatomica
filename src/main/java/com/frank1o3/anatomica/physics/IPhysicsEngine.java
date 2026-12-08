package com.frank1o3.anatomica.physics;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.franklylib.Vec3;

/**
 * Contract for a per-entity soft-body (or otherwise) simulation driving a set
 * of
 * physics nodes over time.
 *
 * <p>
 * This interface intentionally exposes <b>node data only</b> — no legacy scalar
 * getters (position X/Y, rotation, etc). Consumers (models, debug tooling) read
 * node
 * positions and derive whatever they need from that; the engine has no opinion
 * on how
 * its nodes map onto a visible mesh. See {@code IDeformableModel} for the
 * node-to-vertex skinning side of that contract.
 *
 * <p>
 * Implementations are expected to be client-only (physics here is a purely
 * cosmetic,
 * per-client simulation — it does not need to be authoritative or run on a
 * dedicated
 * server), but the interface itself lives common-side so common-side code can
 * reference the type without pulling in client classes.
 */
public interface IPhysicsEngine {

    /** Advances the simulation by one tick. */
    void tick(float deltaTime, LivingEntityLike entity, IBodyConfig config);

    /** Supplies a stable per-instance seed for deterministic, subtle variation between independent bodies. */
    default void setInstanceSeed(long seed) {
    }

    /** Resets all nodes back to their rest positions with zero velocity. */
    void reset();

    /**
     * Number of simulated nodes. Constant for the lifetime of an engine instance.
     */
    int nodeCount();

    /**
     * Rest (undeformed) position of node {@code index}, in the engine's local
     * space.
     */
    Vec3 nodeRestPosition(int index);

    default float nodeRestPositionX(int index) { return nodeRestPosition(index).x(); }
    default float nodeRestPositionY(int index) { return nodeRestPosition(index).y(); }
    default float nodeRestPositionZ(int index) { return nodeRestPosition(index).z(); }

    /**
     * Current simulated position of node {@code index}, as of the last
     * {@link #tick}.
     */
    Vec3 nodePosition(int index);

    /** Primitive coordinate accessors for hot paths that must not allocate vectors. */
    default float nodePositionX(int index) { return nodePosition(index).x(); }
    default float nodePositionY(int index) { return nodePosition(index).y(); }
    default float nodePositionZ(int index) { return nodePosition(index).z(); }

    /** Current simulated velocity of node {@code index}. */
    Vec3 nodeVelocity(int index);

    /**
     * Whether node {@code index} is pinned (never integrated — e.g. an anchor row).
     */
    boolean isNodeFixed(int index);

    /**
     * Computes an interpolated snapshot between the previous and current tick's
     * node
     * positions, to be read via {@link #interpolatedNodePosition(int)} during
     * rendering. Must be called once per frame before rendering reads node data.
     */
    void interpolate(float partialTick);

    /**
     * Interpolated position of node {@code index}, valid after
     * {@link #interpolate}.
     */
    Vec3 interpolatedNodePosition(int index);

    /** Primitive interpolated coordinates for mesh skinning and collision hot paths. */
    default float interpolatedNodeX(int index) { return interpolatedNodePosition(index).x(); }
    default float interpolatedNodeY(int index) { return interpolatedNodePosition(index).y(); }
    default float interpolatedNodeZ(int index) { return interpolatedNodePosition(index).z(); }

    /** True when this engine can accept positional world-contact corrections. */
    default boolean supportsWorldContacts() { return false; }

    /** Applies a non-bouncing positional contact correction to a dynamic node. */
    default void correctNodeContact(int index, float dx, float dy, float dz,
            float normalX, float normalY, float normalZ) { }

    /**
     * Applies an instantaneous impulse to the node(s) nearest {@code localPoint}.
     *
     * <p>Contract:
     * <ul>
     * <li>{@code localPoint} is in the engine's local/model space (the same coordinate space as node rest positions).</li>
     * <li>{@code force} is applied as an instantaneous velocity delta with a Gaussian falloff around the nearest nodes
     *     (see {@code SoftbodyPhysicsEngine.applyImpulse} for the falloff constant).</li>
     * <li>This caller contract is used for softbody interactions between body components.</li>
     * </ul>
     *
     * @param localPoint the target position in local/model space
     * @param force the force vector to apply as an instantaneous velocity delta
     */
    void applyImpulse(Vec3 localPoint, Vec3 force);

    /**
     * Applies an impulse directly to a node. Physics engines with per-node
     * impulse buffers should override this; the default preserves compatibility
     * with engines that only expose point-based impulses.
     */
    default void applyNodeImpulse(int index, Vec3 impulse) {
        applyImpulse(nodeRestPosition(index), impulse);
    }

    /** Primitive overload so collision solvers can enqueue impulses without allocating a vector. */
    default void applyNodeImpulse(int index, float x, float y, float z) {
        applyNodeImpulse(index, new Vec3(x, y, z));
    }
}
