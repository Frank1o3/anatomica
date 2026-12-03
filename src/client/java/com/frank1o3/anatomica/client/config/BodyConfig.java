package com.frank1o3.anatomica.client.config;

import com.frank1o3.anatomica.config.IBodyConfig;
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
    @Range(min = 0.0, max = 0.1)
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
    @ConfigEntry(id = "physics_engine")
    private Identifier physicsEngineId = AnatomicaConfig.PHYSICS_ENGINE_ID.defaultValue();
    @ConfigEntry(id = "model")
    private Identifier modelId = AnatomicaConfig.MODEL_ID.defaultValue();
    @ConfigEntry(id = "show_in_armor")
    private boolean showInArmor = AnatomicaConfig.SHOW_IN_ARMOR.defaultValue();
    @ConfigEntry(id = "body_shape_enabled")
    private boolean bodyShapeEnabled = true;
    @ConfigEntry
    @Range(min = 0.0, max = 1.0)
    private float waist = 0.0f;
    @ConfigEntry
    @Range(min = 0.0, max = 1.0)
    private float hips = 0.0f;
    @ConfigEntry(id = "seat_depth")
    @Range(min = 0.0, max = 1.0)
    private float seatDepth = 0.0f;

    public BodyConfig() {
    }

    /** Creates an independent copy without serializing through NBT. */
    public BodyConfig(BodyConfig other) {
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
        physicsEngineId = other.physicsEngineId;
        modelId = other.modelId;
        showInArmor = other.showInArmor;
        bodyShapeEnabled = other.bodyShapeEnabled;
        waist = other.waist;
        hips = other.hips;
        seatDepth = other.seatDepth;
    }

    // -------------------------------------------------------------------
    // Getters / setters
    // -------------------------------------------------------------------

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
        if (UVLayout.LEGACY_DEFAULT_LEFT.equals(leftUvLayout)) {
            leftUvLayout = UVLayout.DEFAULT_LEFT.copy();
            changed = true;
        }
        if (UVLayout.LEGACY_DEFAULT_RIGHT.equals(rightUvLayout)) {
            rightUvLayout = UVLayout.DEFAULT_RIGHT.copy();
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

    public boolean bodyShapeEnabled() { return bodyShapeEnabled; }
    public void setBodyShapeEnabled(boolean value) { bodyShapeEnabled = value; }
    public float waist() { return waist; }
    public void setWaist(float value) { waist = clampShape(value); }
    public float hips() { return hips; }
    public void setHips(float value) { hips = clampShape(value); }
    public float seatDepth() { return seatDepth; }
    public void setSeatDepth(float value) { seatDepth = clampShape(value); }

    private static float clampShape(float value) {
        return Float.isFinite(value) ? Math.clamp(value, 0.0f, 1.0f) : 0.0f;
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
        tag.putFloat("waist", waist);
        tag.putFloat("hips", hips);
        tag.putFloat("seatDepth", seatDepth);
        return tag;
    }

    /** Reads the legacy NBT profile format. New profiles use FranklyLib JSON. */
    public static BodyConfig fromNbt(CompoundTag tag) {
        BodyConfig config = new BodyConfig();
        for (AnatomicaConfig.RegisteredKey<?> entry : AnatomicaConfig.ENTRIES) {
            entry.readInto(tag, config);
        }
        config.migrateLegacyDefaultUvLayouts();
        config.setBodyShapeEnabled(tag.getBooleanOr("bodyShapeEnabled", true));
        config.setWaist(tag.getFloatOr("waist", 0.0f));
        config.setHips(tag.getFloatOr("hips", 0.0f));
        config.setSeatDepth(tag.getFloatOr("seatDepth", 0.0f));
        return config;
    }

    public BodyConfig copy() {
        return new BodyConfig(this);
    }

    /** Converts to the compact, NBT-free representation used on the network. */
    public BodySyncData toSyncData() {
        return new BodySyncData(breastsEnabled, true, size, petite, offsetX, offsetY, offsetZ,
                leftUvLayout.copy(), rightUvLayout.copy(), spread, cleavage, independentSides, physicsEnabled,
                bounceStrength, softness, physicsEngineId.toString(), modelId.toString(),
                "anatomica:cloth_basic", false, showInArmor, bodyShapeEnabled, waist, hips, seatDepth);
    }

    /** Builds a validated client config from data received from the server. */
    public static BodyConfig fromSyncData(BodySyncData data) {
        BodyConfig config = new BodyConfig();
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
        config.setIndependentSides(data.independentSides());
        config.setPhysicsEnabled(data.physicsEnabled());
        config.setBounceStrength(data.bounceStrength());
        config.setSoftness(data.softness());
        Identifier physicsEngineId = Identifier.tryParse(data.physicsEngineId());
        if (physicsEngineId != null)
            config.setPhysicsEngineId(physicsEngineId);
        Identifier modelId = Identifier.tryParse(data.modelId());
        if (modelId != null)
            config.setModelId(modelId);
        config.setShowInArmor(data.showInArmor());
        config.setBodyShapeEnabled(data.bodyShapeEnabled());
        config.setWaist(data.waist());
        config.setHips(data.hips());
        config.setSeatDepth(data.seatDepth());
        return config;
    }
}
