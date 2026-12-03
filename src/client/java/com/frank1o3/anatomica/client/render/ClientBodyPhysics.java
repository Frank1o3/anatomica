package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.anatomica.physics.LivingEntityLike;
import com.frank1o3.anatomica.physics.PhysicsEngineFactory;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the left and right body physics engines for one tracked entity.
 */
public final class ClientBodyPhysics {

    private static final Map<UUID, ClientBodyPhysics> HOLDERS = new ConcurrentHashMap<>();

    private IPhysicsEngine leftEngine;
    private IPhysicsEngine rightEngine;
    private net.minecraft.resources.Identifier currentEngineId;
    private boolean currentIndependentSides;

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
