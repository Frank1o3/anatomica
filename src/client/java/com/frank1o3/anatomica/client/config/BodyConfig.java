package com.frank1o3.anatomica.client.config;

import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.config.BodyShapePreset;
import com.frank1o3.anatomica.config.FemaleHurtSound;
import com.frank1o3.anatomica.config.Gender;
import com.frank1o3.anatomica.networking.BodySyncData;
import com.frank1o3.anatomica.uv.UVLayout;
import com.frank1o3.franklylib.config.ConfigEntry;
import com.frank1o3.franklylib.config.Range;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

/**
 * A single entity's body customization state. FranklyLib serializes its
 * {@link ConfigEntry}-annotated fields to the active JSON profile; the
 * {@link AnatomicaConfig} key table remains solely to migrate legacy NBT
 * profiles. Network synchronization uses {@link BodySyncData} directly.
 */
public final class BodyConfig implements IBodyConfig {
    static {
        UVLayoutConfigValueHandler.register();
    }

    @ConfigEntry(id = "gender")
    private String genderId = Gender.MALE.id();
    @ConfigEntry(id = "female_hurt_sounds")
    private boolean femaleHurtSoundsEnabled = true;
    @ConfigEntry(id = "female_hurt_sound_volume")
    @Range(min = 0.0, max = 1.0)
    private float femaleHurtSoundVolume = 0.8f;
    @ConfigEntry(id = "female_hurt_sound_pitch")
    @Range(min = 0.5, max = 1.5)
    private float femaleHurtSoundPitch = 1.0f;
    @ConfigEntry(id = "overlay_female_hurt_sound")
    private boolean overlayFemaleHurtSound = true;
    @ConfigEntry(id = "female_hurt_sound")
    private String femaleHurtSoundId = FemaleHurtSound.CONTEXTUAL.name();
    @ConfigEntry(id = "breasts_enabled")
    private boolean breastsEnabled = AnatomicaConfig.BREASTS_ENABLED.defaultValue();
    @ConfigEntry(id = "adult_anatomy_opt_in")
    private boolean adultAnatomyOptIn = true;
    @ConfigEntry
    @Range(min = 0.0, max = 1.0)
    private float size = AnatomicaConfig.SIZE.defaultValue();
    @ConfigEntry
    @Range(min = 0.0, max = 10.0)
    private float petite = AnatomicaConfig.PETITE.defaultValue();
    @ConfigEntry(id = "offset_x")
    @Range(min = -0.5, max = 0.5)
    private float offsetX = AnatomicaConfig.OFFSET_X.defaultValue();
    @ConfigEntry(id = "offset_y")
    @Range(min = -0.5, max = 0.5)
    private float offsetY = AnatomicaConfig.OFFSET_Y.defaultValue();
    @ConfigEntry(id = "offset_z")
    @Range(min = -0.5, max = 0.5)
    private float offsetZ = AnatomicaConfig.OFFSET_Z.defaultValue();
    @ConfigEntry(id = "left_uv_layout")
    private UVLayout leftUvLayout = AnatomicaConfig.LEFT_UV_LAYOUT.defaultValue();
    @ConfigEntry(id = "right_uv_layout")
    private UVLayout rightUvLayout = AnatomicaConfig.RIGHT_UV_LAYOUT.defaultValue();
    @ConfigEntry
    @Range(min = -0.1, max = 0.1)
    private float spread = AnatomicaConfig.SPREAD.defaultValue();
    @ConfigEntry
    @Range(min = 0.0, max = 0.1)
    private float cleavage = AnatomicaConfig.CLEAVAGE.defaultValue();
    @ConfigEntry(id = "independent_sides")
    private boolean independentSides = AnatomicaConfig.INDEPENDENT_SIDES.defaultValue();
    @ConfigEntry(id = "physics_enabled")
    private boolean physicsEnabled = AnatomicaConfig.PHYSICS_ENABLED.defaultValue();
    @ConfigEntry(id = "bounce_strength")
    @Range(min = 0.0, max = 1.0)
    private float bounceStrength = AnatomicaConfig.BOUNCE_STRENGTH.defaultValue();
    @ConfigEntry
    @Range(min = 0.0, max = 1.0)
    private float softness = AnatomicaConfig.SOFTNESS.defaultValue();
    @ConfigEntry(id = "motion_response")
    @Range(min = 0.0, max = 2.0)
    private float motionResponse = AnatomicaConfig.MOTION_RESPONSE.defaultValue();
    @ConfigEntry(id = "physics_damping")
    @Range(min = 0.0, max = 1.0)
    private float physicsDamping = AnatomicaConfig.PHYSICS_DAMPING.defaultValue();
    @ConfigEntry(id = "sag_strength")
    @Range(min = 0.0, max = 1.0)
    private float sagStrength = AnatomicaConfig.SAG_STRENGTH.defaultValue();
    @ConfigEntry(id = "physics_engine")
    private Identifier physicsEngineId = AnatomicaConfig.PHYSICS_ENGINE_ID.defaultValue();
    @ConfigEntry(id = "model")
    private Identifier modelId = AnatomicaConfig.MODEL_ID.defaultValue();
    @ConfigEntry(id = "show_in_armor")
    private boolean showInArmor = AnatomicaConfig.SHOW_IN_ARMOR.defaultValue();
    @ConfigEntry(id = "armor_physics_enabled")
    private boolean armorPhysicsEnabled = AnatomicaConfig.ARMOR_PHYSICS_ENABLED.defaultValue();
    @ConfigEntry(id = "body_shape_enabled")
    private boolean bodyShapeEnabled = true;
    @ConfigEntry(id = "body_shape_preset")
    private String bodyShapePresetId = BodyShapePreset.BALANCED.id();
    @ConfigEntry
    @Range(min = 0.0, max = 1.0)
    private float waist = 0.0f;
    @ConfigEntry
    @Range(min = 0.0, max = 2.2)
    private float hips = 0.0f;
    @ConfigEntry(id = "seat_depth")
    @Range(min = 0.0, max = 2.2)
    private float seatDepth = 0.0f;
    @ConfigEntry(id = "thigh_shape")
    @Range(min = 0.0, max = 2.2)
    private float thighShape = 0.0f;
    @ConfigEntry(id = "hip_curve_start")
    @Range(min = 0.0, max = 1.0)
    private float hipCurveStart = 0.5f;

    public BodyConfig() {
    }

    /** Creates an independent copy without serializing through NBT. */
    public BodyConfig(BodyConfig other) {
        genderId = other.genderId;
        femaleHurtSoundsEnabled = other.femaleHurtSoundsEnabled;
        femaleHurtSoundVolume = other.femaleHurtSoundVolume;
        femaleHurtSoundPitch = other.femaleHurtSoundPitch;
        overlayFemaleHurtSound = other.overlayFemaleHurtSound;
        femaleHurtSoundId = other.femaleHurtSoundId;
        breastsEnabled = other.breastsEnabled;
        adultAnatomyOptIn = true;
        size = other.size;
        petite = other.petite;
        offsetX = other.offsetX;
        offsetY = other.offsetY;
        offsetZ = other.offsetZ;
        leftUvLayout = other.leftUvLayout.copy();
        rightUvLayout = other.rightUvLayout.copy();
        spread = other.spread;
        cleavage = other.cleavage;
        independentSides = other.independentSides;
        physicsEnabled = other.physicsEnabled;
        bounceStrength = other.bounceStrength;
        softness = other.softness;
        motionResponse = other.motionResponse;
        physicsDamping = other.physicsDamping;
        sagStrength = other.sagStrength;
        physicsEngineId = other.physicsEngineId;
        modelId = other.modelId;
        showInArmor = other.showInArmor;
        armorPhysicsEnabled = other.armorPhysicsEnabled;
        bodyShapeEnabled = other.bodyShapeEnabled;
        bodyShapePresetId = other.bodyShapePresetId;
        waist = other.waist;
        hips = other.hips;
        seatDepth = other.seatDepth;
        thighShape = other.thighShape;
        hipCurveStart = other.hipCurveStart;
    }

    // -------------------------------------------------------------------
    // Getters / setters
    // -------------------------------------------------------------------

    public Gender gender() { return Gender.fromId(genderId); }
    public void setGender(Gender value) {
        Gender next = value == null ? Gender.MALE : value;
        genderId = next.id();
        if (next == Gender.FEMALE) {
            breastsEnabled = true;
            bodyShapeEnabled = true;
            femaleHurtSoundsEnabled = true;
        }
    }
    public boolean femaleHurtSoundsEnabled() { return femaleHurtSoundsEnabled; }
    public void setFemaleHurtSoundsEnabled(boolean value) { femaleHurtSoundsEnabled = value; }
    public float femaleHurtSoundVolume() { return femaleHurtSoundVolume; }
    public void setFemaleHurtSoundVolume(float value) { femaleHurtSoundVolume = AnatomicaConfig.FEMALE_HURT_SOUND_VOLUME.clamp(value); }
    public float femaleHurtSoundPitch() { return femaleHurtSoundPitch; }
    public void setFemaleHurtSoundPitch(float value) { femaleHurtSoundPitch = AnatomicaConfig.FEMALE_HURT_SOUND_PITCH.clamp(value); }
    public boolean overlayFemaleHurtSound() { return overlayFemaleHurtSound; }
    public void setOverlayFemaleHurtSound(boolean value) { overlayFemaleHurtSound = value; }
    public FemaleHurtSound femaleHurtSound() {
        return FemaleHurtSound.fromId(femaleHurtSoundId);
    }
    public void setFemaleHurtSound(FemaleHurtSound value) {
        femaleHurtSoundId = (value == null ? FemaleHurtSound.CONTEXTUAL : value).name();
    }

    public boolean breastsEnabled() {
        return breastsEnabled;
    }

    public void setBreastsEnabled(boolean value) {
        this.breastsEnabled = value;
    }

    public boolean adultAnatomyOptIn() {
        return true;
    }

    public void setAdultAnatomyOptIn(boolean value) {
        // Retain the serialized field for old profile/network compatibility,
        // but anatomy is no longer gated behind a separate opt-in.
        this.adultAnatomyOptIn = true;
    }

    public float size() {
        return size;
    }

    public void setSize(float value) {
        this.size = AnatomicaConfig.SIZE.clamp(value);
    }

    public float petite() {
        return petite;
    }

    public void setPetite(float value) {
        this.petite = AnatomicaConfig.PETITE.clamp(value);
    }

    public float offsetX() {
        return offsetX;
    }

    public void setOffsetX(float value) {
        this.offsetX = AnatomicaConfig.OFFSET_X.clamp(value);
    }

    public float offsetY() {
        return offsetY;
    }

    public void setOffsetY(float value) {
        this.offsetY = AnatomicaConfig.OFFSET_Y.clamp(value);
    }

    public float offsetZ() {
        return offsetZ;
    }

    public void setOffsetZ(float value) {
        this.offsetZ = AnatomicaConfig.OFFSET_Z.clamp(value);
    }

    public UVLayout leftUvLayout() {
        return leftUvLayout;
    }

    public void setLeftUvLayout(UVLayout value) {
        this.leftUvLayout = AnatomicaConfig.LEFT_UV_LAYOUT.clamp(value);
    }

    public UVLayout rightUvLayout() {
        return rightUvLayout;
    }

    public void setRightUvLayout(UVLayout value) {
        this.rightUvLayout = AnatomicaConfig.RIGHT_UV_LAYOUT.clamp(value);
    }

    /** Updates profiles that still contain the previous untouched face defaults. */
    public boolean migrateLegacyDefaultUvLayouts() {
        boolean changed = false;
        if (UVLayout.LEGACY_DEFAULT_LEFT.equals(leftUvLayout)
                || UVLayout.PRE_UV_FIX_DEFAULT_LEFT.equals(leftUvLayout)
                || UVLayout.PREVIOUS_DEFAULT_LEFT.equals(leftUvLayout)
                || UVLayout.PREVIOUS_1_3_0_DEFAULT_LEFT.equals(leftUvLayout)) {
            leftUvLayout = UVLayout.DEFAULT_LEFT.copy();
            changed = true;
        }
        if (UVLayout.LEGACY_DEFAULT_RIGHT.equals(rightUvLayout)
                || UVLayout.PRE_UV_FIX_DEFAULT_RIGHT.equals(rightUvLayout)
                || UVLayout.PREVIOUS_DEFAULT_RIGHT.equals(rightUvLayout)
                || UVLayout.PREVIOUS_1_3_0_DEFAULT_RIGHT.equals(rightUvLayout)) {
            rightUvLayout = UVLayout.DEFAULT_RIGHT.copy();
            changed = true;
        }
        return changed;
    }

    /** Firmer defaults for untouched profiles from before the motion tuning update. */
    public boolean migrateLegacyDefaultPhysicsFeel() {
        boolean changed = false;
        if (Float.compare(softness, 0.35f) == 0) {
            softness = AnatomicaConfig.SOFTNESS.defaultValue();
            changed = true;
        }
        if (Float.compare(physicsDamping, 0.5f) == 0) {
            physicsDamping = AnatomicaConfig.PHYSICS_DAMPING.defaultValue();
            changed = true;
        }
        return changed;
    }

    /** Moves untouched placement defaults to the near-touching, zero-cleavage layout. */
    public boolean migrateLegacyBreastPlacement() {
        boolean changed = false;
        if (Math.abs(spread - 0.03f) < 0.00001f) {
            spread = AnatomicaConfig.SPREAD.defaultValue();
            changed = true;
        }
        if (Math.abs(cleavage - 0.06f) < 0.00001f) {
            cleavage = AnatomicaConfig.CLEAVAGE.defaultValue();
            changed = true;
        }
        return changed;
    }

    public float spread() {
        return spread;
    }

    public void setSpread(float value) {
        this.spread = AnatomicaConfig.SPREAD.clamp(value);
    }

    public float cleavage() {
        return cleavage;
    }

    public void setCleavage(float value) {
        this.cleavage = AnatomicaConfig.CLEAVAGE.clamp(value);
    }

    public boolean independentSides() {
        return independentSides;
    }

    public void setIndependentSides(boolean value) {
        this.independentSides = value;
    }

    public boolean physicsEnabled() {
        return physicsEnabled;
    }

    public void setPhysicsEnabled(boolean value) {
        this.physicsEnabled = value;
    }

    public float bounceStrength() {
        return bounceStrength;
    }

    public void setBounceStrength(float value) {
        this.bounceStrength = AnatomicaConfig.BOUNCE_STRENGTH.clamp(value);
    }

    public float softness() {
        return softness;
    }

    public void setSoftness(float value) {
        this.softness = AnatomicaConfig.SOFTNESS.clamp(value);
    }

    public float motionResponse() { return motionResponse; }
    public void setMotionResponse(float value) { motionResponse = AnatomicaConfig.MOTION_RESPONSE.clamp(value); }
    public float physicsDamping() { return physicsDamping; }
    public void setPhysicsDamping(float value) { physicsDamping = AnatomicaConfig.PHYSICS_DAMPING.clamp(value); }
    public float sagStrength() { return sagStrength; }
    public void setSagStrength(float value) { sagStrength = AnatomicaConfig.SAG_STRENGTH.clamp(value); }

    public Identifier physicsEngineId() {
        return physicsEngineId;
    }

    public void setPhysicsEngineId(Identifier value) {
        this.physicsEngineId = AnatomicaConfig.PHYSICS_ENGINE_ID.clamp(value);
    }

    public Identifier modelId() {
        return modelId;
    }

    public void setModelId(Identifier value) {
        this.modelId = AnatomicaConfig.MODEL_ID.clamp(value);
    }

    public boolean showInArmor() {
        return showInArmor;
    }

    public void setShowInArmor(boolean value) {
        this.showInArmor = value;
    }
    public boolean armorPhysicsEnabled() { return armorPhysicsEnabled; }
    public void setArmorPhysicsEnabled(boolean value) { armorPhysicsEnabled = value; }

    public boolean bodyShapeEnabled() { return bodyShapeEnabled; }
    public void setBodyShapeEnabled(boolean value) { bodyShapeEnabled = value; }
    public BodyShapePreset bodyShapePreset() { return BodyShapePreset.fromId(bodyShapePresetId); }
    public void setBodyShapePreset(BodyShapePreset value) {
        BodyShapePreset preset = value == null ? BodyShapePreset.BALANCED : value;
        bodyShapePresetId = preset.id();
        hips = Math.min(hips, preset.maxHips());
        seatDepth = Math.min(seatDepth, preset.maxSeatDepth());
        hipCurveStart = preset.defaultHipCurveStart();
    }
    public boolean normalizeBodyShapePreset() {
        BodyShapePreset preset = bodyShapePreset();
        boolean changed = !preset.id().equals(bodyShapePresetId);
        bodyShapePresetId = preset.id();
        float clampedHips = Math.clamp(hips, 0.0f, preset.maxHips());
        float clampedSeat = Math.clamp(seatDepth, 0.0f, preset.maxSeatDepth());
        changed |= Float.compare(hips, clampedHips) != 0;
        changed |= Float.compare(seatDepth, clampedSeat) != 0;
        hips = clampedHips;
        seatDepth = clampedSeat;
        return changed;
    }
    public float waist() { return waist; }
    public void setWaist(float value) { waist = clampShape(value); }
    public float hips() { return hips; }
    public void setHips(float value) { hips = clampShape(value, 2.2f); }
    public float seatDepth() { return seatDepth; }
    public void setSeatDepth(float value) { seatDepth = clampShape(value, 2.2f); }
    public float thighShape() { return thighShape; }
    public void setThighShape(float value) { thighShape = clampShape(value, 2.2f); }
    public float hipCurveStart() { return hipCurveStart; }
    public void setHipCurveStart(float value) { hipCurveStart = clampShape(value); }

    private static float clampShape(float value) {
        return clampShape(value, 1.0f);
    }

    private static float clampShape(float value, float max) {
        return Float.isFinite(value) ? Math.clamp(value, 0.0f, max) : 0.0f;
    }

    // -------------------------------------------------------------------
    // Serialization
    // -------------------------------------------------------------------

    /**
     * Serializes the legacy NBT profile format for backwards-compatible migration.
     */
    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        for (AnatomicaConfig.RegisteredKey<?> entry : AnatomicaConfig.ENTRIES) {
            entry.writeInto(tag, this);
        }
        tag.putBoolean("bodyShapeEnabled", bodyShapeEnabled);
        tag.putString("bodyShapePreset", bodyShapePresetId);
        tag.putFloat("waist", waist);
        tag.putFloat("hips", hips);
        tag.putFloat("seatDepth", seatDepth);
        tag.putFloat("thighShape", thighShape);
        tag.putFloat("hipCurveStart", hipCurveStart);
        tag.putFloat("motionResponse", motionResponse);
        tag.putFloat("physicsDamping", physicsDamping);
        tag.putFloat("sagStrength", sagStrength);
        tag.putBoolean("armorPhysicsEnabled", armorPhysicsEnabled);
        return tag;
    }

    /** Reads the legacy NBT profile format. New profiles use FranklyLib JSON. */
    public static BodyConfig fromNbt(CompoundTag tag) {
        BodyConfig config = new BodyConfig();
        for (AnatomicaConfig.RegisteredKey<?> entry : AnatomicaConfig.ENTRIES) {
            entry.readInto(tag, config);
        }
        config.migrateLegacyDefaultUvLayouts();
        config.migrateLegacyBreastPlacement();
        config.setBodyShapeEnabled(tag.getBooleanOr("bodyShapeEnabled", true));
        config.bodyShapePresetId = tag.getStringOr("bodyShapePreset", BodyShapePreset.BALANCED.id());
        config.setWaist(tag.getFloatOr("waist", 0.0f));
        config.setHips(tag.getFloatOr("hips", 0.0f));
        config.setSeatDepth(tag.getFloatOr("seatDepth", 0.0f));
        config.setThighShape(tag.getFloatOr("thighShape", 0.0f));
        config.normalizeBodyShapePreset();
        config.setHipCurveStart(tag.getFloatOr("hipCurveStart", 0.5f));
        config.setMotionResponse(tag.getFloatOr("motionResponse", 1.0f));
        config.setPhysicsDamping(tag.getFloatOr("physicsDamping", 0.5f));
        config.setSagStrength(tag.getFloatOr("sagStrength", 0.5f));
        config.setArmorPhysicsEnabled(tag.getBooleanOr("armorPhysicsEnabled", false));
        config.migrateLegacyDefaultPhysicsFeel();
        return config;
    }

    public BodyConfig copy() {
        return new BodyConfig(this);
    }

    /** Converts to the compact, NBT-free representation used on the network. */
    public BodySyncData toSyncData() {
        return new BodySyncData(genderId, femaleHurtSoundsEnabled, femaleHurtSoundVolume, femaleHurtSoundPitch,
                overlayFemaleHurtSound, femaleHurtSoundId,
                breastsEnabled, true, size, petite, offsetX, offsetY, offsetZ,
                leftUvLayout.copy(), rightUvLayout.copy(), spread, cleavage, independentSides, physicsEnabled,
                bounceStrength, softness, physicsEngineId.toString(), modelId.toString(), bodyShapePresetId,
                "anatomica:cloth_basic", false, showInArmor, bodyShapeEnabled, waist, hips, seatDepth,
                thighShape, hipCurveStart, motionResponse, physicsDamping, sagStrength, armorPhysicsEnabled);
    }

    /** Builds a validated client config from data received from the server. */
    public static BodyConfig fromSyncData(BodySyncData data) {
        BodyConfig config = new BodyConfig();
        config.setGender(Gender.fromId(data.genderId()));
        config.setFemaleHurtSoundsEnabled(data.femaleHurtSoundsEnabled());
        config.setFemaleHurtSoundVolume(data.femaleHurtSoundVolume());
        config.setFemaleHurtSoundPitch(data.femaleHurtSoundPitch());
        config.setOverlayFemaleHurtSound(data.overlayFemaleHurtSound());
        config.setFemaleHurtSound(FemaleHurtSound.fromId(data.femaleHurtSoundId()));
        config.setBreastsEnabled(data.breastsEnabled());
        config.setAdultAnatomyOptIn(data.adultAnatomyOptIn());
        config.setSize(data.size());
        config.setPetite(data.petite());
        config.setOffsetX(data.offsetX());
        config.setOffsetY(data.offsetY());
        config.setOffsetZ(data.offsetZ());
        config.setLeftUvLayout(data.leftUvLayout());
        config.setRightUvLayout(data.rightUvLayout());
        config.migrateLegacyDefaultUvLayouts();
        config.setSpread(data.spread());
        config.setCleavage(data.cleavage());
        config.migrateLegacyBreastPlacement();
        config.setIndependentSides(data.independentSides());
        config.setPhysicsEnabled(data.physicsEnabled());
        config.setBounceStrength(data.bounceStrength());
        config.setSoftness(data.softness());
        config.setMotionResponse(data.motionResponse());
        config.setPhysicsDamping(data.physicsDamping());
        config.migrateLegacyDefaultPhysicsFeel();
        config.setSagStrength(data.sagStrength());
        Identifier physicsEngineId = Identifier.tryParse(data.physicsEngineId());
        if (physicsEngineId != null)
            config.setPhysicsEngineId(physicsEngineId);
        Identifier modelId = Identifier.tryParse(data.modelId());
        if (modelId != null)
            config.setModelId(modelId);
        config.setShowInArmor(data.showInArmor());
        config.setArmorPhysicsEnabled(data.armorPhysicsEnabled());
        config.setBodyShapeEnabled(data.bodyShapeEnabled());
        config.bodyShapePresetId = data.bodyShapePresetId();
        config.setWaist(data.waist());
        config.setHips(data.hips());
        config.setSeatDepth(data.seatDepth());
        config.setThighShape(data.thighShape());
        config.setHipCurveStart(data.hipCurveStart());
        config.normalizeBodyShapePreset();
        return config;
    }
}
