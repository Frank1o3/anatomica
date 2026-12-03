package com.frank1o3.anatomica.client.registry;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.client.SimdSupport;
import com.frank1o3.anatomica.client.model.BoxDeformableModel;
import com.frank1o3.anatomica.client.model.VariantDeformableModel;
import com.frank1o3.anatomica.client.physics.AdvancedSoftbodyPhysicsEngine;
import com.frank1o3.anatomica.client.physics.SoftbodyPhysicsEngine;
import com.frank1o3.anatomica.model.ModelFactory;
import com.frank1o3.anatomica.physics.PhysicsEngineFactory;

import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;

/**
 * Registries for the pluggable, mod-extensible content in Anatomica:
 * physics engines and deformable body models.
 * All are defaulted registries so an unknown id resolves to a safe built-in
 * default rather than crashing.
 *
 * <p>
 * Built-in entries are registered client-side in {@code AnatomicaClient}, since
 * both physics simulation and mesh rendering are client-only concerns — this
 * class
 * only declares the registries themselves, common-side, so config validation
 * ({@code IdentifierConfigKey}) can reference them without pulling in client
 * code.
 */
public final class AnatomicaRegistries {

    private static final ResourceKey<Registry<PhysicsEngineFactory>> PHYSICS_ENGINES_KEY = ResourceKey
            .createRegistryKey(Anatomica.id("physics_engines"));

    public static final DefaultedRegistry<PhysicsEngineFactory> PHYSICS_ENGINES = FabricRegistryBuilder
            .createDefaulted(PHYSICS_ENGINES_KEY, Anatomica.id("softbody"))
            .buildAndRegister();

    private static final ResourceKey<Registry<ModelFactory>> INNER_MODELS_KEY = ResourceKey
            .createRegistryKey(Anatomica.id("inner_models"));

    public static final DefaultedRegistry<ModelFactory> INNER_MODELS = FabricRegistryBuilder
            .createDefaulted(INNER_MODELS_KEY, Anatomica.id("box"))
            .buildAndRegister();

    private AnatomicaRegistries() {
    }

    public static void registerClient() {
        Registry.register(AnatomicaRegistries.PHYSICS_ENGINES, Anatomica.id("softbody"),
                SoftbodyPhysicsEngine::new);
        Registry.register(AnatomicaRegistries.PHYSICS_ENGINES, Anatomica.id("advanced_softbody"),
                AdvancedSoftbodyPhysicsEngine::new);
        if (SimdSupport.isAvailable()) {
            // Using an anonymous class or a decoupled lambda hides
            // 'AdvancedSoftbodySimdEngine'
            // from the JVM class verifier until this specific branch executes.
            Registry.register(PHYSICS_ENGINES, Anatomica.id("advanced_softbody_simd"), () -> {
                return new com.frank1o3.anatomica.client.physics.AdvancedSoftbodySimdEngine();
            });
        } else {
            Anatomica.LOGGER.info(
                    "SIMD physics engine unavailable — launch with --add-modules jdk.incubator.vector to enable it");
        }

        Registry.register(AnatomicaRegistries.INNER_MODELS, Anatomica.id("box"), BoxDeformableModel::new);
        Registry.register(INNER_MODELS, Anatomica.id("tapered"), () -> new VariantDeformableModel(
                Anatomica.id("tapered"), Component.translatable("model.anatomica.tapered"), 0.20f, 1.0f, 0.0f));
        Registry.register(INNER_MODELS, Anatomica.id("shallow"), () -> new VariantDeformableModel(
                Anatomica.id("shallow"), Component.translatable("model.anatomica.shallow"), 0.0f, 0.78f, 0.0f));
        Registry.register(INNER_MODELS, Anatomica.id("compact"), () -> new VariantDeformableModel(
                Anatomica.id("compact"), Component.translatable("model.anatomica.compact"), 0.18f, 0.88f, 0.32f));

    }
}
