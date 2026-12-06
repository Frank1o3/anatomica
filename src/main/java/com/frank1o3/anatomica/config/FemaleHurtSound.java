package com.frank1o3.anatomica.config;

public enum FemaleHurtSound {
    CONTEXTUAL,
    RANDOM,
    HIT_GRUNT,
    SHARP_HIT,
    HARD_IMPACT,
    HEAVY_BODY_GRUNT;

    public static FemaleHurtSound fromId(String id) {
        try {
            return valueOf(id);
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return CONTEXTUAL;
        }
    }
}
