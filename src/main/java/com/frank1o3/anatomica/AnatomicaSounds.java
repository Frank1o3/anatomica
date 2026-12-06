package com.frank1o3.anatomica;

import com.frank1o3.anatomica.config.FemaleHurtSound;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;

/** Sound events used by Anatomica's client-side gender presentation. */
public final class AnatomicaSounds {
    public static final Identifier HIT_GRUNT_ID = Anatomica.id("female_hit_grunt");
    public static final Identifier SHARP_HIT_ID = Anatomica.id("female_sharp_hit");
    public static final Identifier HARD_IMPACT_ID = Anatomica.id("female_hard_impact");
    public static final Identifier HEAVY_BODY_GRUNT_ID = Anatomica.id("female_heavy_body_grunt");

    public static final SoundEvent HIT_GRUNT = SoundEvent.createVariableRangeEvent(HIT_GRUNT_ID);
    public static final SoundEvent SHARP_HIT = SoundEvent.createVariableRangeEvent(SHARP_HIT_ID);
    public static final SoundEvent HARD_IMPACT = SoundEvent.createVariableRangeEvent(HARD_IMPACT_ID);
    public static final SoundEvent HEAVY_BODY_GRUNT = SoundEvent.createVariableRangeEvent(HEAVY_BODY_GRUNT_ID);

    private AnatomicaSounds() { }

    public static void register() {
        Registry.register(BuiltInRegistries.SOUND_EVENT, HIT_GRUNT_ID, HIT_GRUNT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, SHARP_HIT_ID, SHARP_HIT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, HARD_IMPACT_ID, HARD_IMPACT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, HEAVY_BODY_GRUNT_ID, HEAVY_BODY_GRUNT);
    }

    public static SoundEvent forVariant(FemaleHurtSound variant) {
        return switch (variant) {
            case HIT_GRUNT -> HIT_GRUNT;
            case SHARP_HIT -> SHARP_HIT;
            case HARD_IMPACT -> HARD_IMPACT;
            case HEAVY_BODY_GRUNT -> HEAVY_BODY_GRUNT;
            case CONTEXTUAL, RANDOM -> HIT_GRUNT;
        };
    }
}
