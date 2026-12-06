package com.frank1o3.anatomica.config;

import com.frank1o3.anatomica.uv.UVLayout;

import net.minecraft.resources.Identifier;

public interface IBodyConfig {

    Gender gender();
    void setGender(Gender value);

    boolean femaleHurtSoundsEnabled();
    void setFemaleHurtSoundsEnabled(boolean value);
    float femaleHurtSoundVolume();
    void setFemaleHurtSoundVolume(float value);
    float femaleHurtSoundPitch();
    void setFemaleHurtSoundPitch(float value);
    boolean overlayFemaleHurtSound();
    void setOverlayFemaleHurtSound(boolean value);
    FemaleHurtSound femaleHurtSound();
    void setFemaleHurtSound(FemaleHurtSound value);

    boolean breastsEnabled();

    void setBreastsEnabled(boolean value);

    boolean adultAnatomyOptIn();

    void setAdultAnatomyOptIn(boolean value);

    float size();

    void setSize(float value);

    float petite();

    void setPetite(float value);

    float offsetX();

    void setOffsetX(float value);

    float offsetY();

    void setOffsetY(float value);

    float offsetZ();

    void setOffsetZ(float value);

    UVLayout leftUvLayout();

    void setLeftUvLayout(UVLayout value);

    UVLayout rightUvLayout();

    void setRightUvLayout(UVLayout value);

    float spread();

    void setSpread(float value);

    float cleavage();

    void setCleavage(float value);

    boolean independentSides();

    void setIndependentSides(boolean value);

    boolean physicsEnabled();

    void setPhysicsEnabled(boolean value);

    float bounceStrength();

    void setBounceStrength(float value);

    float softness();

    void setSoftness(float value);

    float motionResponse();
    void setMotionResponse(float value);

    float physicsDamping();
    void setPhysicsDamping(float value);

    float sagStrength();
    void setSagStrength(float value);

    boolean armorPhysicsEnabled();
    void setArmorPhysicsEnabled(boolean value);

    Identifier physicsEngineId();

    void setPhysicsEngineId(Identifier value);

    Identifier modelId();

    void setModelId(Identifier value);

    boolean showInArmor();

    void setShowInArmor(boolean value);

    boolean bodyShapeEnabled();
    void setBodyShapeEnabled(boolean value);
    default BodyShapePreset bodyShapePreset() { return BodyShapePreset.BALANCED; }
    default void setBodyShapePreset(BodyShapePreset value) { }
    float waist();
    void setWaist(float value);
    float hips();
    void setHips(float value);
    float seatDepth();
    void setSeatDepth(float value);
    float thighShape();
    void setThighShape(float value);
    float hipCurveStart();
    void setHipCurveStart(float value);

    IBodyConfig copy();
}
