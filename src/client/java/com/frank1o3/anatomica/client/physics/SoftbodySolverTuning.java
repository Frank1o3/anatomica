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
    public static final int MAX_SUBSTEPS = 48;
    public static final int MIN_CONSTRAINT_PASSES = 1;
    public static final int MAX_CONSTRAINT_PASSES = 8;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve(Anatomica.MOD_ID)
            .resolve("physics.properties");

    private static int standardSubsteps = AdvancedSoftbodySolverConfig.PHYSICS_ITERATIONS;
    private static int optimizedSubsteps = AdvancedSoftbodySolverConfig.OPTIMIZED_PHYSICS_ITERATIONS;
    private static int constraintPasses = 1;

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

    public static void setStandardSubsteps(int value) {
        standardSubsteps = clamp(value, MIN_SUBSTEPS, MAX_SUBSTEPS);
    }

    public static void setOptimizedSubsteps(int value) {
        optimizedSubsteps = clamp(value, MIN_SUBSTEPS, MAX_SUBSTEPS);
    }

    public static void setConstraintPasses(int value) {
        constraintPasses = clamp(value, MIN_CONSTRAINT_PASSES, MAX_CONSTRAINT_PASSES);
    }

    public static void save() {
        Properties values = new Properties();
        values.setProperty("standard_substeps", Integer.toString(standardSubsteps));
        values.setProperty("optimized_substeps", Integer.toString(optimizedSubsteps));
        values.setProperty("constraint_passes", Integer.toString(constraintPasses));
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static long mix64(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
