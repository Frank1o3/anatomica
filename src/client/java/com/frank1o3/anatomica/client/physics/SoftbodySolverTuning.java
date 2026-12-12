package com.frank1o3.anatomica.client.physics;

import com.frank1o3.anatomica.Anatomica;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Client-local solver quality controls, kept separate from synchronized body appearance settings. */
public final class SoftbodySolverTuning {

    public static final int MIN_SUBSTEPS = 1;
    public static final int MAX_SUBSTEPS = 64;
    public static final int MIN_CONSTRAINT_PASSES = 1;
    public static final int MAX_CONSTRAINT_PASSES = 12;
    public static final float MIN_REACTIVITY_SCALE = 0.0f;
    public static final float MAX_REACTIVITY_SCALE = 2.0f;
    public static final float MIN_ADAPTATION_RATE = 0.01f;
    public static final float MAX_ADAPTATION_RATE = 0.5f;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve(Anatomica.MOD_ID)
            .resolve("physics.properties");

    private static int standardSubsteps = AdvancedSoftbodySolverConfig.PHYSICS_ITERATIONS;
    private static int optimizedSubsteps = AdvancedSoftbodySolverConfig.OPTIMIZED_PHYSICS_ITERATIONS;
    private static int constraintPasses = 1;
    private static float reactivityScale = AdvancedSoftbodySolverConfig.REACTIVITY_SCALE;
    private static float adaptationRate = AdvancedSoftbodySolverConfig.ADAPTATION_RATE;
    private static boolean worldBlockContacts;
    private static boolean breastMeshCollisions = true;
    private static boolean flexiCollisionIntegration = true;

    static {
        load();
    }

    private SoftbodySolverTuning() {
    }

    public static int standardSubsteps() {
        return standardSubsteps;
    }

    public static int optimizedSubsteps() {
        return optimizedSubsteps;
    }

    public static int constraintPasses() {
        return constraintPasses;
    }

    public static float reactivityScale() {
        return reactivityScale;
    }

    public static float adaptationRate() {
        return adaptationRate;
    }

    public static boolean worldBlockContacts() { return worldBlockContacts; }
    public static boolean breastMeshCollisions() { return breastMeshCollisions; }
    public static boolean flexiCollisionIntegration() { return flexiCollisionIntegration; }

    public static void setStandardSubsteps(int value) {
        standardSubsteps = clamp(value, MIN_SUBSTEPS, MAX_SUBSTEPS);
    }

    public static void setOptimizedSubsteps(int value) {
        optimizedSubsteps = clamp(value, MIN_SUBSTEPS, MAX_SUBSTEPS);
    }

    public static void setConstraintPasses(int value) {
        constraintPasses = clamp(value, MIN_CONSTRAINT_PASSES, MAX_CONSTRAINT_PASSES);
    }

    public static void setReactivityScale(float value) {
        reactivityScale = clamp(value, MIN_REACTIVITY_SCALE, MAX_REACTIVITY_SCALE);
    }

    public static void setAdaptationRate(float value) {
        adaptationRate = clamp(value, MIN_ADAPTATION_RATE, MAX_ADAPTATION_RATE);
    }

    public static void setWorldBlockContacts(boolean value) { worldBlockContacts = value; }
    public static void setBreastMeshCollisions(boolean value) { breastMeshCollisions = value; }
    public static void setFlexiCollisionIntegration(boolean value) { flexiCollisionIntegration = value; }

    /** Restores all client-local solver options to their shipped defaults. */
    public static void resetToDefaults() {
        standardSubsteps = AdvancedSoftbodySolverConfig.PHYSICS_ITERATIONS;
        optimizedSubsteps = AdvancedSoftbodySolverConfig.OPTIMIZED_PHYSICS_ITERATIONS;
        constraintPasses = 1;
        reactivityScale = AdvancedSoftbodySolverConfig.REACTIVITY_SCALE;
        adaptationRate = AdvancedSoftbodySolverConfig.ADAPTATION_RATE;
        worldBlockContacts = false;
        breastMeshCollisions = true;
        flexiCollisionIntegration = true;
        save();
    }

    public static void save() {
        Properties values = new Properties();
        values.setProperty("standard_substeps", Integer.toString(standardSubsteps));
        values.setProperty("optimized_substeps", Integer.toString(optimizedSubsteps));
        values.setProperty("constraint_passes", Integer.toString(constraintPasses));
        values.setProperty("reactivity_scale", Float.toString(reactivityScale));
        values.setProperty("adaptation_rate", Float.toString(adaptationRate));
        values.setProperty("world_block_contacts", Boolean.toString(worldBlockContacts));
        values.setProperty("movement_colliders", Boolean.toString(breastMeshCollisions));
        values.setProperty("flexicollision_integration", Boolean.toString(flexiCollisionIntegration));
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                values.store(writer, "Anatomica client soft-body solver tuning");
            }
        } catch (IOException exception) {
            Anatomica.LOGGER.error("Could not save soft-body solver tuning", exception);
        }
    }

    /** Adds a stable +/-2% mass spread so independent mirrored solvers do not remain perfectly identical. */
    public static void varyNodeMasses(float[] masses, float[] inverseMasses, boolean[] fixed, long seed) {
        for (int i = 0; i < masses.length; i++) {
            if (fixed[i]) continue;
            long mixed = mix64(seed + 0x9E3779B97F4A7C15L * (i + 1L));
            float unit = (mixed >>> 40) * (1.0f / (1 << 24));
            float factor = 0.98f + unit * 0.04f;
            masses[i] *= factor;
            inverseMasses[i] = 1.0f / masses[i];
        }
    }

    private static void load() {
        if (Files.notExists(FILE)) return;
        Properties values = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            values.load(reader);
            standardSubsteps = parse(values, "standard_substeps", standardSubsteps,
                    MIN_SUBSTEPS, MAX_SUBSTEPS);
            optimizedSubsteps = parse(values, "optimized_substeps", optimizedSubsteps,
                    MIN_SUBSTEPS, MAX_SUBSTEPS);
            constraintPasses = parse(values, "constraint_passes", constraintPasses,
                    MIN_CONSTRAINT_PASSES, MAX_CONSTRAINT_PASSES);
            reactivityScale = parseFloat(values, "reactivity_scale", reactivityScale,
                    MIN_REACTIVITY_SCALE, MAX_REACTIVITY_SCALE);
            adaptationRate = parseFloat(values, "adaptation_rate", adaptationRate,
                    MIN_ADAPTATION_RATE, MAX_ADAPTATION_RATE);
            worldBlockContacts = Boolean.parseBoolean(values.getProperty("world_block_contacts", "false"));
            // Keep the existing config key stable while Anatomica delegates collisions to FlexiCollision.
            breastMeshCollisions = Boolean.parseBoolean(values.getProperty("movement_colliders", "true"));
            flexiCollisionIntegration = Boolean.parseBoolean(
                    values.getProperty("flexicollision_integration", "true"));
        } catch (IOException exception) {
            Anatomica.LOGGER.error("Could not load soft-body solver tuning", exception);
        }
    }

    private static int parse(Properties values, String key, int fallback, int min, int max) {
        try {
            return clamp(Integer.parseInt(values.getProperty(key, Integer.toString(fallback))), min, max);
        } catch (NumberFormatException exception) {
            Anatomica.LOGGER.warn("Invalid '{}' in soft-body solver tuning; using {}", key, fallback);
            return fallback;
        }
    }

    private static float parseFloat(Properties values, String key, float fallback, float min, float max) {
        try {
            return clamp(Float.parseFloat(values.getProperty(key, Float.toString(fallback))), min, max);
        } catch (NumberFormatException exception) {
            Anatomica.LOGGER.warn("Invalid '{}' in soft-body solver tuning; using {}", key, fallback);
            return fallback;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) return min;
        return Math.max(min, Math.min(value, max));
    }

    private static long mix64(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
