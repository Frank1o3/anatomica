package com.frank1o3.anatomica.physics;

/**
 * Produces a fresh {@link IPhysicsEngine} instance for a client entity.
 */
@FunctionalInterface
public interface PhysicsEngineFactory {
    IPhysicsEngine create();
}
