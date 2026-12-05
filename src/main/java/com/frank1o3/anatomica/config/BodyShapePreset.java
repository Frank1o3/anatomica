package com.frank1o3.anatomica.config;

/** Silhouette presets control the available hip and seat shaping range. */
public enum BodyShapePreset {
    BALANCED("balanced", "body_shape_preset.anatomica.balanced", 1.0f, 1.0f, 0.50f),
    MODEL("model", "body_shape_preset.anatomica.model", 0.65f, 0.65f, 0.68f),
    CURVY("curvy", "body_shape_preset.anatomica.curvy", 1.4f, 1.25f, 0.40f),
    THICK("thick", "body_shape_preset.anatomica.thick", 1.8f, 1.65f, 0.30f),
    WIDE_HIPS("wide_hips", "body_shape_preset.anatomica.wide_hips", 2.2f, 0.9f, 0.32f);

    private final String id;
    private final String translationKey;
    private final float maxHips;
    private final float maxSeatDepth;
    private final float defaultHipCurveStart;

    BodyShapePreset(String id, String translationKey, float maxHips, float maxSeatDepth,
            float defaultHipCurveStart) {
        this.id = id;
        this.translationKey = translationKey;
        this.maxHips = maxHips;
        this.maxSeatDepth = maxSeatDepth;
        this.defaultHipCurveStart = defaultHipCurveStart;
    }

    public String id() { return id; }
    public String translationKey() { return translationKey; }
    public float maxHips() { return maxHips; }
    public float maxSeatDepth() { return maxSeatDepth; }
    public float defaultHipCurveStart() { return defaultHipCurveStart; }

    public static BodyShapePreset fromId(String id) {
        for (BodyShapePreset preset : values()) {
            if (preset.id.equals(id)) return preset;
        }
        return BALANCED;
    }
}
