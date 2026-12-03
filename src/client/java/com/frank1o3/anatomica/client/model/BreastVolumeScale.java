package com.frank1o3.anatomica.client.model;

/**
 * Shared mapping from the volume setting to the simulated depth scale.
 */
public final class BreastVolumeScale {

    private static final float MIN_SETTING = 0.0f;
    private static final float DEFAULT_SETTING = 0.75f;
    private static final float MAX_SETTING = 10.0f;
    private static final float MIN_DEPTH_SCALE = 0.82f;
    private static final float MAX_DEPTH_SCALE = 1.35f;

    private BreastVolumeScale() {
    }

    /**
     * Keeps the existing default neutral while mapping the full slider range to
     * a useful, bounded change in chest-to-front projection.
     */
    public static float depthScale(float setting) {
        float value = Math.clamp(setting, MIN_SETTING, MAX_SETTING);
        if (value <= DEFAULT_SETTING) {
            float amount = (value - MIN_SETTING) / (DEFAULT_SETTING - MIN_SETTING);
            return MIN_DEPTH_SCALE + (1.0f - MIN_DEPTH_SCALE) * amount;
        }

        float amount = (value - DEFAULT_SETTING) / (MAX_SETTING - DEFAULT_SETTING);
        return 1.0f + (MAX_DEPTH_SCALE - 1.0f) * amount;
    }
}
