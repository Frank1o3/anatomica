package com.frank1o3.anatomica.networking;

import com.frank1o3.anatomica.uv.UVDirection;
import com.frank1o3.anatomica.uv.UVLayout;
import com.frank1o3.anatomica.uv.UVQuad;
import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;

/**
 * Dedicated-server-safe, compact representation of the values a remote client
 * needs to render a body. This deliberately has no NBT or client-config
 * dependency: the on-wire form is fixed-width where possible and UV
 * coordinates occupy one byte (their valid range is 0..64).
 */
public record BodySyncData(
        String genderId, boolean femaleHurtSoundsEnabled, float femaleHurtSoundVolume, float femaleHurtSoundPitch,
        boolean overlayFemaleHurtSound, String femaleHurtSoundId,
        boolean breastsEnabled, boolean adultAnatomyOptIn, float size, float petite, float offsetX, float offsetY,
        float offsetZ,
        UVLayout leftUvLayout, UVLayout rightUvLayout, float spread, float cleavage,
        boolean independentSides, boolean physicsEnabled, float bounceStrength, float softness,
        String physicsEngineId, String modelId, String bodyShapePresetId,
        // Legacy garment fields remain reserved in the sync record.
        String clothModelId, boolean clothEnabled,
        boolean showInArmor, boolean bodyShapeEnabled, float waist, float hips, float seatDepth,
        float thighShape, float hipCurveStart, float motionResponse, float physicsDamping, float sagStrength,
        boolean armorPhysicsEnabled) {

    private static final int MAX_IDENTIFIER_LENGTH = 128;

    /** NBT codec used exclusively for server-side saved data. */
    public static final Codec<BodySyncData> NBT_CODEC = CompoundTag.CODEC.xmap(BodySyncData::fromNbt,
            BodySyncData::toNbt);

    public static void encode(RegistryFriendlyByteBuf buffer, BodySyncData data) {
        int flags = (data.breastsEnabled ? 1 : 0)
                | (data.independentSides ? 1 << 1 : 0)
                | (data.physicsEnabled ? 1 << 2 : 0)
                | (data.showInArmor ? 1 << 3 : 0)
                | (data.clothEnabled ? 1 << 4 : 0)
                | (data.adultAnatomyOptIn ? 1 << 5 : 0)
                | (data.armorPhysicsEnabled ? 1 << 6 : 0);
        buffer.writeByte(flags);
        writeUnit(buffer, data.size);
        writeVolume(buffer, data.petite);
        writeOffset(buffer, data.offsetX);
        writeOffset(buffer, data.offsetY);
        writeOffset(buffer, data.offsetZ);
        writeLayout(buffer, data.leftUvLayout);
        writeLayout(buffer, data.rightUvLayout);
        writeSignedSmallUnit(buffer, data.spread);
        writeSmallUnit(buffer, data.cleavage);
        writeUnit(buffer, data.bounceStrength);
        writeUnit(buffer, data.softness);
        buffer.writeUtf(data.physicsEngineId, MAX_IDENTIFIER_LENGTH);
        buffer.writeUtf(data.modelId, MAX_IDENTIFIER_LENGTH);
        buffer.writeUtf(data.bodyShapePresetId, MAX_IDENTIFIER_LENGTH);
        buffer.writeUtf(data.clothModelId, MAX_IDENTIFIER_LENGTH);
        buffer.writeBoolean(data.bodyShapeEnabled);
        buffer.writeUtf(data.genderId, 16);
        buffer.writeBoolean(data.femaleHurtSoundsEnabled);
        writeUnit(buffer, data.femaleHurtSoundVolume);
        writeUnit(buffer, data.femaleHurtSoundPitch - 0.5f);
        buffer.writeBoolean(data.overlayFemaleHurtSound);
        buffer.writeUtf(data.femaleHurtSoundId, 32);
        writeUnit(buffer, data.waist);
        writeShapeUnit(buffer, data.hips);
        writeShapeUnit(buffer, data.seatDepth);
        writeShapeUnit(buffer, data.thighShape);
        writeUnit(buffer, data.hipCurveStart);
        writeDoubleUnit(buffer, data.motionResponse);
        writeUnit(buffer, data.physicsDamping);
        writeUnit(buffer, data.sagStrength);
    }

    public static BodySyncData decode(RegistryFriendlyByteBuf buffer) {
        int flags = buffer.readUnsignedByte();
        float size = readUnit(buffer);
        float petite = readVolume(buffer);
        float offsetX = readOffset(buffer);
        float offsetY = readOffset(buffer);
        float offsetZ = readOffset(buffer);
        UVLayout left = readLayout(buffer);
        UVLayout right = readLayout(buffer);
        float spread = readSignedSmallUnit(buffer);
        float cleavage = readSmallUnit(buffer);
        float bounce = readUnit(buffer);
        float softness = readUnit(buffer);
        String physicsEngine = buffer.readUtf(MAX_IDENTIFIER_LENGTH);
        String model = buffer.readUtf(MAX_IDENTIFIER_LENGTH);
        String bodyShapePreset = buffer.readUtf(MAX_IDENTIFIER_LENGTH);
        String clothModel = buffer.readUtf(MAX_IDENTIFIER_LENGTH);
        boolean bodyShapeEnabled = buffer.readBoolean();
        String genderId = buffer.readUtf(16);
        boolean femaleHurtSoundsEnabled = buffer.readBoolean();
        float femaleHurtSoundVolume = readUnit(buffer);
        float femaleHurtSoundPitch = readUnit(buffer) + 0.5f;
        boolean overlayFemaleHurtSound = buffer.readBoolean();
        String femaleHurtSoundId = buffer.readUtf(32);
        float waist = readUnit(buffer);
        float hips = readShapeUnit(buffer);
        float seatDepth = readShapeUnit(buffer);
        float thighShape = readShapeUnit(buffer);
        float hipCurveStart = readUnit(buffer);
        float motionResponse = readDoubleUnit(buffer);
        float physicsDamping = readUnit(buffer);
        float sagStrength = readUnit(buffer);
        return new BodySyncData(genderId, femaleHurtSoundsEnabled, femaleHurtSoundVolume, femaleHurtSoundPitch,
                overlayFemaleHurtSound, femaleHurtSoundId,
                (flags & 1) != 0, (flags & (1 << 5)) != 0, size, petite, offsetX, offsetY, offsetZ,
                left, right,
                spread, cleavage, (flags & (1 << 1)) != 0, (flags & (1 << 2)) != 0, bounce, softness,
                physicsEngine, model, bodyShapePreset, clothModel, (flags & (1 << 4)) != 0,
                (flags & (1 << 3)) != 0, bodyShapeEnabled, waist, hips, seatDepth, thighShape,
                hipCurveStart, motionResponse, physicsDamping, sagStrength, (flags & (1 << 6)) != 0);
    }

    /** Normalizes legacy profiles that still carry a false opt-in flag. */
    public BodySyncData forTracking() {
        if (adultAnatomyOptIn) {
            return this;
        }
        return new BodySyncData(genderId, femaleHurtSoundsEnabled, femaleHurtSoundVolume, femaleHurtSoundPitch,
                overlayFemaleHurtSound, femaleHurtSoundId,
                breastsEnabled, true, size, petite, offsetX, offsetY, offsetZ,
                leftUvLayout, rightUvLayout, spread, cleavage, independentSides, physicsEnabled,
                bounceStrength, softness, physicsEngineId, modelId, bodyShapePresetId, clothModelId, clothEnabled,
                showInArmor, bodyShapeEnabled, waist, hips, seatDepth, thighShape,
                hipCurveStart, motionResponse, physicsDamping, sagStrength, armorPhysicsEnabled);
    }

    private static void writeUnit(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round(Math.clamp(value, 0.0F, 1.0F) * 65535.0F));
    }

    private static float readUnit(RegistryFriendlyByteBuf buffer) {
        return buffer.readUnsignedShort() / 65535.0F;
    }

    private static void writeShapeUnit(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round(Math.clamp(value, 0.0F, 2.2F) / 2.2F * 65535.0F));
    }

    private static float readShapeUnit(RegistryFriendlyByteBuf buffer) {
        return buffer.readUnsignedShort() / 65535.0F * 2.2F;
    }

    private static void writeDoubleUnit(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round(Math.clamp(value, 0.0F, 2.0F) * 32767.5F));
    }

    private static float readDoubleUnit(RegistryFriendlyByteBuf buffer) {
        return buffer.readUnsignedShort() * 2.0F / 65535.0F;
    }

    private static void writeVolume(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round(Math.clamp(value, 0.0F, 10.0F) * 65535.0F / 10.0F));
    }

    private static float readVolume(RegistryFriendlyByteBuf buffer) {
        return buffer.readUnsignedShort() * 10.0F / 65535.0F;
    }

    private static void writeOffset(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round((Math.clamp(value, -0.5F, 0.5F) + 0.5F) * 65535.0F));
    }

    private static float readOffset(RegistryFriendlyByteBuf buffer) {
        return buffer.readUnsignedShort() / 65535.0F - 0.5F;
    }

    private static void writeSmallUnit(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round(Math.clamp(value, 0.0F, 0.1F) * 655350.0F));
    }

    private static float readSmallUnit(RegistryFriendlyByteBuf buffer) {
        return buffer.readUnsignedShort() / 655350.0F;
    }

    private static void writeSignedSmallUnit(RegistryFriendlyByteBuf buffer, float value) {
        buffer.writeShort(Math.round(Math.clamp(value, -0.1F, 0.1F) * (32767.0F / 0.1F)));
    }

    private static float readSignedSmallUnit(RegistryFriendlyByteBuf buffer) {
        return buffer.readShort() * (0.1F / 32767.0F);
    }

    private static void writeLayout(RegistryFriendlyByteBuf buffer, UVLayout layout) {
        for (UVDirection direction : UVDirection.values()) {
            UVQuad quad = layout.get(direction);
            buffer.writeBoolean(quad != null);
            if (quad != null) {
                buffer.writeByte(quad.x1());
                buffer.writeByte(quad.y1());
                buffer.writeByte(quad.x2());
                buffer.writeByte(quad.y2());
            }
        }
    }

    private static UVLayout readLayout(RegistryFriendlyByteBuf buffer) {
        UVLayout layout = new UVLayout();
        for (UVDirection direction : UVDirection.values()) {
            if (buffer.readBoolean()) {
                layout.put(direction, new UVQuad(buffer.readUnsignedByte(), buffer.readUnsignedByte(),
                        buffer.readUnsignedByte(), buffer.readUnsignedByte()));
            }
        }
        return layout;
    }

    private CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("breastsEnabled", breastsEnabled);
        tag.putBoolean("adultAnatomyOptIn", adultAnatomyOptIn);
        tag.putFloat("size", size);
        tag.putFloat("petite", petite);
        tag.putFloat("offsetX", offsetX);
        tag.putFloat("offsetY", offsetY);
        tag.putFloat("offsetZ", offsetZ);
        tag.put("leftUvLayout", writeLayout(leftUvLayout));
        tag.put("rightUvLayout", writeLayout(rightUvLayout));
        tag.putFloat("spread", spread);
        tag.putFloat("cleavage", cleavage);
        tag.putBoolean("independentSides", independentSides);
        tag.putBoolean("physicsEnabled", physicsEnabled);
        tag.putFloat("bounceStrength", bounceStrength);
        tag.putFloat("softness", softness);
        tag.putString("physicsEngineId", physicsEngineId);
        tag.putString("modelId", modelId);
        tag.putString("bodyShapePresetId", bodyShapePresetId);
        tag.putString("clothModelId", clothModelId);
        tag.putBoolean("clothEnabled", clothEnabled);
        tag.putBoolean("showInArmor", showInArmor);
        tag.putBoolean("bodyShapeEnabled", bodyShapeEnabled);
        tag.putString("genderId", genderId);
        tag.putBoolean("femaleHurtSoundsEnabled", femaleHurtSoundsEnabled);
        tag.putFloat("femaleHurtSoundVolume", femaleHurtSoundVolume);
        tag.putFloat("femaleHurtSoundPitch", femaleHurtSoundPitch);
        tag.putBoolean("overlayFemaleHurtSound", overlayFemaleHurtSound);
        tag.putString("femaleHurtSoundId", femaleHurtSoundId);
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

    private static BodySyncData fromNbt(CompoundTag tag) {
        return new BodySyncData(tag.getStringOr("genderId", "male"),
                tag.getBooleanOr("femaleHurtSoundsEnabled", true),
                tag.getFloatOr("femaleHurtSoundVolume", 0.8f),
                tag.getFloatOr("femaleHurtSoundPitch", 1.0f),
                tag.getBooleanOr("overlayFemaleHurtSound", true),
                tag.getStringOr("femaleHurtSoundId", "CONTEXTUAL"),
                tag.getBooleanOr("breastsEnabled", false), tag.getBooleanOr("adultAnatomyOptIn", false),
                tag.getFloatOr("size", 0.5F),
                tag.getFloatOr("petite", 0.0F), tag.getFloatOr("offsetX", 0.0F),
                tag.getFloatOr("offsetY", 0.0F), tag.getFloatOr("offsetZ", 0.0F),
                readLayout(tag.getCompoundOrEmpty("leftUvLayout")), readLayout(tag.getCompoundOrEmpty("rightUvLayout")),
                tag.getFloatOr("spread", 0.0F), tag.getFloatOr("cleavage", 0.0F),
                tag.getBooleanOr("independentSides", false), tag.getBooleanOr("physicsEnabled", true),
                tag.getFloatOr("bounceStrength", 0.5F), tag.getFloatOr("softness", 0.5F),
                tag.getStringOr("physicsEngineId", "anatomica:softbody"),
                tag.getStringOr("modelId", "anatomica:box"),
                tag.getStringOr("bodyShapePresetId", "balanced"),
                tag.getStringOr("clothModelId", "anatomica:cloth_basic"),
                tag.getBooleanOr("clothEnabled", true),
                tag.getBooleanOr("showInArmor", true),
                tag.getBooleanOr("bodyShapeEnabled", true), tag.getFloatOr("waist", 0.0f),
                tag.getFloatOr("hips", 0.0f), tag.getFloatOr("seatDepth", 0.0f),
                tag.getFloatOr("thighShape", 0.0f),
                tag.getFloatOr("hipCurveStart", 0.5f), tag.getFloatOr("motionResponse", 1.0f),
                tag.getFloatOr("physicsDamping", 0.5f), tag.getFloatOr("sagStrength", 0.5f),
                tag.getBooleanOr("armorPhysicsEnabled", false));
    }

    private static CompoundTag writeLayout(UVLayout layout) {
        CompoundTag tag = new CompoundTag();
        for (UVDirection direction : UVDirection.values()) {
            UVQuad quad = layout.get(direction);
            if (quad == null) {
                continue;
            }
            CompoundTag quadTag = new CompoundTag();
            quadTag.putInt("x1", quad.x1());
            quadTag.putInt("y1", quad.y1());
            quadTag.putInt("x2", quad.x2());
            quadTag.putInt("y2", quad.y2());
            tag.put(direction.getSaveName(), quadTag);
        }
        return tag;
    }

    private static UVLayout readLayout(CompoundTag tag) {
        UVLayout layout = new UVLayout();
        for (UVDirection direction : UVDirection.values()) {
            if (!tag.contains(direction.getSaveName())) {
                continue;
            }
            CompoundTag quadTag = tag.getCompoundOrEmpty(direction.getSaveName());
            layout.put(direction, new UVQuad(quadTag.getIntOr("x1", 0), quadTag.getIntOr("y1", 0),
                    quadTag.getIntOr("x2", 0), quadTag.getIntOr("y2", 0)));
        }
        return layout;
    }
}
