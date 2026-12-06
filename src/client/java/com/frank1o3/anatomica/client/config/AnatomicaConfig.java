package com.frank1o3.anatomica.client.config;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.client.config.keys.BooleanConfigKey;
import com.frank1o3.anatomica.client.config.keys.FloatConfigKey;
import com.frank1o3.anatomica.client.config.keys.IdentifierConfigKey;
import com.frank1o3.anatomica.client.config.keys.EnumConfigKey;
import com.frank1o3.anatomica.client.config.keys.UVLayoutConfigKey;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.config.FemaleHurtSound;
import com.frank1o3.anatomica.config.Gender;
import com.frank1o3.anatomica.uv.UVLayout;

import net.minecraft.nbt.CompoundTag;

/**
 * The full, ordered table of {@link BodyConfig} fields, each paired with the
 * {@link BodyConfigKey} that validates/(de)serializes it.
 */
public final class AnatomicaConfig {

        public static final BooleanConfigKey BREASTS_ENABLED = new BooleanConfigKey("breasts_enabled", false);
        public static final EnumConfigKey<Gender> GENDER = new EnumConfigKey<>("gender", Gender.class, Gender.MALE);
        public static final BooleanConfigKey FEMALE_HURT_SOUNDS = new BooleanConfigKey("female_hurt_sounds", true);
        public static final FloatConfigKey FEMALE_HURT_SOUND_VOLUME = new FloatConfigKey("female_hurt_sound_volume", 0.8f, 0.0f, 1.0f);
        public static final FloatConfigKey FEMALE_HURT_SOUND_PITCH = new FloatConfigKey("female_hurt_sound_pitch", 1.0f, 0.5f, 1.5f);
        public static final BooleanConfigKey OVERLAY_FEMALE_HURT_SOUND = new BooleanConfigKey("overlay_female_hurt_sound", true);
        public static final EnumConfigKey<FemaleHurtSound> FEMALE_HURT_SOUND = new EnumConfigKey<>(
                        "female_hurt_sound", FemaleHurtSound.class, FemaleHurtSound.CONTEXTUAL);
        public static final BooleanConfigKey ADULT_ANATOMY_OPT_IN = new BooleanConfigKey("adult_anatomy_opt_in", true);
        public static final FloatConfigKey SIZE = new FloatConfigKey("size", 0.5f, 0.0f, 1.0f);
        public static final FloatConfigKey PETITE = new FloatConfigKey("petite", 0.75f, 0.0f, 10.0f);
        public static final FloatConfigKey OFFSET_X = new FloatConfigKey("offset_x", 0.0f, -0.5f, 0.5f);
        public static final FloatConfigKey OFFSET_Y = new FloatConfigKey("offset_y", 0.0f, -0.5f, 0.5f);
        public static final FloatConfigKey OFFSET_Z = new FloatConfigKey("offset_z", 0.0f, -0.5f, 0.5f);
        public static final FloatConfigKey SPREAD = new FloatConfigKey("spread", 0.0f, 0.0f, 0.1f);
        public static final FloatConfigKey CLEAVAGE = new FloatConfigKey("cleavage", 0.0f, 0.0f, 0.1f);
        public static final UVLayoutConfigKey LEFT_UV_LAYOUT = new UVLayoutConfigKey("left_uv_layout",
                        UVLayout.DEFAULT_LEFT);
        public static final UVLayoutConfigKey RIGHT_UV_LAYOUT = new UVLayoutConfigKey("right_uv_layout",
                        UVLayout.DEFAULT_RIGHT);
        public static final BooleanConfigKey INDEPENDENT_SIDES = new BooleanConfigKey("independent_sides", true);
        public static final BooleanConfigKey PHYSICS_ENABLED = new BooleanConfigKey("physics_enabled", true);
        public static final FloatConfigKey BOUNCE_STRENGTH = new FloatConfigKey("bounce_strength", 0.25f, 0.0f, 1.0f);
        public static final FloatConfigKey SOFTNESS = new FloatConfigKey("softness", 0.2f, 0.0f, 1.0f);
        public static final FloatConfigKey MOTION_RESPONSE = new FloatConfigKey("motion_response", 1.0f, 0.0f, 2.0f);
        public static final FloatConfigKey PHYSICS_DAMPING = new FloatConfigKey("physics_damping", 0.7f, 0.0f, 1.0f);
        public static final FloatConfigKey SAG_STRENGTH = new FloatConfigKey("sag_strength", 0.5f, 0.0f, 1.0f);
        public static final IdentifierConfigKey PHYSICS_ENGINE_ID = new IdentifierConfigKey("physics_engine",
                        Anatomica.id("advanced_softbody"),
                        () -> AnatomicaRegistries.PHYSICS_ENGINES);
        public static final IdentifierConfigKey MODEL_ID = new IdentifierConfigKey("model", Anatomica.id("box"),
                        () -> AnatomicaRegistries.INNER_MODELS);
        public static final BooleanConfigKey SHOW_IN_ARMOR = new BooleanConfigKey("show_in_armor", false);
        public static final BooleanConfigKey ARMOR_PHYSICS_ENABLED = new BooleanConfigKey("armor_physics_enabled", false);
        public static final List<RegisteredKey<?>> ENTRIES = List.of(
                        entry(GENDER, BodyConfig::gender, BodyConfig::setGender),
                        entry(FEMALE_HURT_SOUNDS, BodyConfig::femaleHurtSoundsEnabled, BodyConfig::setFemaleHurtSoundsEnabled),
                        entry(FEMALE_HURT_SOUND_VOLUME, BodyConfig::femaleHurtSoundVolume, BodyConfig::setFemaleHurtSoundVolume),
                        entry(FEMALE_HURT_SOUND_PITCH, BodyConfig::femaleHurtSoundPitch, BodyConfig::setFemaleHurtSoundPitch),
                        entry(OVERLAY_FEMALE_HURT_SOUND, BodyConfig::overlayFemaleHurtSound, BodyConfig::setOverlayFemaleHurtSound),
                        entry(FEMALE_HURT_SOUND, BodyConfig::femaleHurtSound, BodyConfig::setFemaleHurtSound),
                        entry(BREASTS_ENABLED, BodyConfig::breastsEnabled, BodyConfig::setBreastsEnabled),
                        entry(ADULT_ANATOMY_OPT_IN, BodyConfig::adultAnatomyOptIn, BodyConfig::setAdultAnatomyOptIn),
                        entry(SIZE, BodyConfig::size, BodyConfig::setSize),
                        entry(PETITE, BodyConfig::petite, BodyConfig::setPetite),
                        entry(OFFSET_X, BodyConfig::offsetX, BodyConfig::setOffsetX),
                        entry(OFFSET_Y, BodyConfig::offsetY, BodyConfig::setOffsetY),
                        entry(OFFSET_Z, BodyConfig::offsetZ, BodyConfig::setOffsetZ),
                        entry(SPREAD, BodyConfig::spread, BodyConfig::setSpread),
                        entry(CLEAVAGE, BodyConfig::cleavage, BodyConfig::setCleavage),
                        entry(INDEPENDENT_SIDES, BodyConfig::independentSides, BodyConfig::setIndependentSides),
                        entry(PHYSICS_ENABLED, BodyConfig::physicsEnabled, BodyConfig::setPhysicsEnabled),
                        entry(BOUNCE_STRENGTH, BodyConfig::bounceStrength, BodyConfig::setBounceStrength),
                        entry(SOFTNESS, BodyConfig::softness, BodyConfig::setSoftness),
                        entry(MOTION_RESPONSE, BodyConfig::motionResponse, BodyConfig::setMotionResponse),
                        entry(PHYSICS_DAMPING, BodyConfig::physicsDamping, BodyConfig::setPhysicsDamping),
                        entry(SAG_STRENGTH, BodyConfig::sagStrength, BodyConfig::setSagStrength),
                        entry(PHYSICS_ENGINE_ID, BodyConfig::physicsEngineId, BodyConfig::setPhysicsEngineId),
                        entry(MODEL_ID, BodyConfig::modelId, BodyConfig::setModelId),
                        entry(SHOW_IN_ARMOR, BodyConfig::showInArmor, BodyConfig::setShowInArmor),
                        entry(ARMOR_PHYSICS_ENABLED, BodyConfig::armorPhysicsEnabled, BodyConfig::setArmorPhysicsEnabled),
                        entry(LEFT_UV_LAYOUT, BodyConfig::leftUvLayout, BodyConfig::setLeftUvLayout),
                        entry(RIGHT_UV_LAYOUT, BodyConfig::rightUvLayout, BodyConfig::setRightUvLayout));

        static {
                UVLayoutConfigValueHandler.register();
        }

        private AnatomicaConfig() {
        }

        private static <T> RegisteredKey<T> entry(BodyConfigKey<T> key, Function<BodyConfig, T> getter,
                        BiConsumer<BodyConfig, T> setter) {
                return new RegisteredKey<>(key, getter, setter);
        }

        /**
         * Pairs a {@link BodyConfigKey} with the getter/setter it drives on
         * {@link BodyConfig}.
         */
        public record RegisteredKey<T>(BodyConfigKey<T> key, Function<BodyConfig, T> getter,
                        BiConsumer<BodyConfig, T> setter) {
                void writeInto(CompoundTag tag, BodyConfig config) {
                        key.write(tag, getter.apply(config));
                }

                void readInto(CompoundTag tag, BodyConfig config) {
                        setter.accept(config, key.read(tag));
                }
        }
}
