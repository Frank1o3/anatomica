package com.frank1o3.anatomica.physics;

/** Shared offsets for the optional animated breast-bounds handoff to FlexiCollision. */
public final class AnatomicaColliderLayout {
    public static final int BREAST_LAYERS_PER_SIDE = 5;
    public static final int BREAST_BOX_COUNT = BREAST_LAYERS_PER_SIDE * 2;
    public static final int BOX_COMPONENTS = 6;
    public static final int BODY_BOX_COUNT = 7;
    public static final int BODY_BOX_VALUES = BODY_BOX_COUNT * BOX_COMPONENTS;
    public static final int BREAST_BOX_VALUES = BREAST_BOX_COUNT * BOX_COMPONENTS;
    public static final int SNAPSHOT_VALUES = BODY_BOX_VALUES + BREAST_BOX_VALUES;

    private static final float[][] DEFAULT_BODY_BOXES = {
            {-0.20f, 0.0f, -0.14f, 0.20f, 1.80f, 0.14f},
            {-0.25f, 0.75f, -0.125f, 0.25f, 1.50f, 0.125f},
            {-0.25f, 1.50f, -0.25f, 0.25f, 1.80f, 0.25f},
            {-0.50f, 0.75f, -0.125f, -0.25f, 1.50f, 0.125f},
            {0.25f, 0.75f, -0.125f, 0.50f, 1.50f, 0.125f},
            {-0.125f, 0.0f, -0.125f, 0.0f, 0.80f, 0.125f},
            {0.0f, 0.0f, -0.125f, 0.125f, 0.80f, 0.125f}
    };

    private AnatomicaColliderLayout() { }

    public static void writeDefaultBodyBoxes(float[] output, int offset) {
        for (int i = 0; i < BODY_BOX_COUNT; i++) {
            System.arraycopy(DEFAULT_BODY_BOXES[i], 0, output, offset + i * BOX_COMPONENTS, BOX_COMPONENTS);
        }
    }

    public static void writeDefaultBreastBoxes(float[] output, int offset) {
        for (int side = 0; side < 2; side++) {
            float centerX = side == 0 ? -0.126f : 0.126f;
            for (int layer = 0; layer < BREAST_LAYERS_PER_SIDE; layer++) {
                int i = offset + (side * BREAST_LAYERS_PER_SIDE + layer) * BOX_COMPONENTS;
                float front = 0.15f + layer * 0.035f;
                output[i] = centerX - 0.08f;
                output[i + 1] = 0.91f;
                output[i + 2] = front - 0.02f;
                output[i + 3] = centerX + 0.08f;
                output[i + 4] = 1.28f;
                output[i + 5] = front + 0.055f;
            }
        }
    }

    public static void clearBreastBoxes(float[] output, int offset) {
        java.util.Arrays.fill(output, offset, offset + BREAST_BOX_VALUES, 0.0f);
    }
}
